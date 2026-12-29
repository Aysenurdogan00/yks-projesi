package com.example.deneme1.service;

import com.example.deneme1.model.Payment;
import com.example.deneme1.model.PremiumPlan;
import com.example.deneme1.model.User;
import com.example.deneme1.repository.PaymentRepository;
import com.example.deneme1.repository.UserRepository;
import com.iyzipay.Options;
import com.iyzipay.model.Address;
import com.iyzipay.model.BasketItem;
import com.iyzipay.model.BasketItemType;
import com.iyzipay.model.Buyer;
import com.iyzipay.model.Cancel;
import com.iyzipay.request.CreateCancelRequest;
import com.iyzipay.model.CheckoutForm;
import com.iyzipay.model.CheckoutFormInitialize;
import com.iyzipay.model.Currency;
import com.iyzipay.model.Locale;
import com.iyzipay.model.PaymentGroup;
import com.iyzipay.request.CreateCheckoutFormInitializeRequest;
import com.iyzipay.request.RetrieveCheckoutFormRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// iyzico "Checkout Form" (barındırılan ödeme sayfası) akışı:
//   1) startCheckout  -> iyzico'da ödeme formu oluştur, kullanıcıyı paymentPageUrl'e yönlendir
//   2) kullanıcı kartını iyzico'nun sayfasında girer (kart bilgisi bizim sunucudan HİÇ geçmez)
//   3) iyzico tarayıcıyı callbackUrl'e döndürür ve token gönderir
//   4) completeCheckout -> token ile iyzico'dan sonucu SUNUCUDAN SUNUCUYA sorgula, başarılıysa premium aç
@Service
public class PremiumService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Value("${iyzico.api-key:}")
    private String apiKey;

    @Value("${iyzico.secret-key:}")
    private String secretKey;

    @Value("${iyzico.base-url:https://sandbox-api.iyzipay.com}")
    private String baseUrl;

    // iyzico'nun kullanıcıyı geri döndüreceği adresin başı (canlıda alan adın olur)
    @Value("${app.base-url:http://localhost:8081}")
    private String appBaseUrl;

    // iyzico hesabında webhook imzası (X-IYZ-SIGNATURE-V3) aktif edildikten sonra true yap
    @Value("${iyzico.webhook-require-signature:false}")
    private boolean webhookRequireSignature;

    private static final Logger log = LoggerFactory.getLogger(PremiumService.class);

    private Options options() {
        if (apiKey.isBlank() || secretKey.isBlank()) {
            throw new RuntimeException("iyzico anahtarları ayarlanmamış (IYZICO_API_KEY / IYZICO_SECRET_KEY).");
        }
        Options o = new Options();
        o.setApiKey(apiKey);
        o.setSecretKey(secretKey);
        o.setBaseUrl(baseUrl);
        return o;
    }

    // Sayfaya gömülecek iyzico form kodu (+ gömme olmazsa yedek olarak iyzico sayfa adresi)
    public record CheckoutStart(String formContent, String paymentPageUrl) {
    }

    // iyzico bazı sürümlerde form kodunu Base64 döndürür; düz HTML/JS ise olduğu gibi bırak
    private static String decodeContent(String c) {
        if (c == null) return "";
        if (c.contains("<")) return c;
        try {
            return new String(java.util.Base64.getDecoder().decode(c), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return c;
        }
    }

    // 1) Ödeme formunu başlat. Dönen değer: kullanıcının yönlendirileceği iyzico ödeme sayfası adresi.
    public CheckoutStart startCheckout(User user, PremiumPlan plan, String ip) {
        Options options = options();
        String ref = UUID.randomUUID().toString();

        CreateCheckoutFormInitializeRequest req = new CreateCheckoutFormInitializeRequest();
        req.setLocale(Locale.TR.getValue());
        req.setConversationId(ref);
        req.setPrice(plan.getPrice());
        req.setPaidPrice(plan.getPrice());
        req.setCurrency(Currency.TRY.name());
        req.setBasketId(ref);
        req.setPaymentGroup(PaymentGroup.PRODUCT.name());
        req.setCallbackUrl(appBaseUrl + "/api/premium/callback");

        // SANDBOX: iyzico alıcı bilgisi ister; gerçek TC/telefon/adres alınmaz, test değerleri kullanılır.
        // (Canlıya geçilirse bunlar kullanıcıdan alınmalı.)
        String fullName = user.getName() == null ? "" : user.getName().trim();
        int sp = fullName.lastIndexOf(' ');
        String name = sp > 0 ? fullName.substring(0, sp) : (fullName.isEmpty() ? "Kullanıcı" : fullName);
        String surname = sp > 0 ? fullName.substring(sp + 1) : "-";

        Buyer buyer = new Buyer();
        buyer.setId(String.valueOf(user.getId()));
        buyer.setName(name);
        buyer.setSurname(surname);
        buyer.setEmail(user.getEmail());
        buyer.setIdentityNumber("74300864791");
        buyer.setGsmNumber("+905350000000");
        buyer.setRegistrationAddress("Test Mah. Test Sok. No:1 Gaziantep");
        buyer.setIp(ip);
        buyer.setCity("Gaziantep");
        buyer.setCountry("Turkey");
        req.setBuyer(buyer);

        Address address = new Address();
        address.setContactName(fullName.isEmpty() ? "Kullanıcı" : fullName);
        address.setCity("Gaziantep");
        address.setCountry("Turkey");
        address.setAddress("Test Mah. Test Sok. No:1 Gaziantep");
        req.setShippingAddress(address);
        req.setBillingAddress(address);

        BasketItem item = new BasketItem();
        item.setId(plan.name());
        item.setName(plan.getLabel());
        item.setCategory1("Premium Üyelik");
        item.setItemType(BasketItemType.VIRTUAL.name());
        item.setPrice(plan.getPrice());
        req.setBasketItems(List.of(item));

        CheckoutFormInitialize init = CheckoutFormInitialize.create(req, options);
        if (!"success".equals(init.getStatus()) || init.getToken() == null || init.getPaymentPageUrl() == null) {
            throw new RuntimeException("Ödeme başlatılamadı: " + init.getErrorMessage());
        }

        cancelPending(user.getId(), "Yeni ödeme başlatıldı"); // eski yarım kalanlar kapansın

        Payment payment = new Payment();
        payment.setUser(user);
        payment.setPlan(plan);
        payment.setAmount(plan.getPrice());
        payment.setCurrency("TRY");
        payment.setStatus(Payment.Status.PENDING);
        payment.setCheckoutToken(init.getToken());
        paymentRepository.save(payment);

        return new CheckoutStart(decodeContent(init.getCheckoutFormContent()), init.getPaymentPageUrl());
    }

    // 4) Kullanıcı iyzico'dan dönünce sonucu iyzico'ya SORARAK doğrula.
    // Tarayıcıdan gelen hiçbir bilgiye güvenmiyoruz; sadece token'ı alıp sonucu kendimiz sorguluyoruz.
    // finalizeFailure=true (callback): iyzico "ödeme olmadı" derse kaydı FAILED yap.
    // finalizeFailure=false (webhook): ödeme olmadıysa dokunma (kullanıcı formda tekrar deneyebilir).
    @Transactional
    public Payment completeCheckout(String token, boolean finalizeFailure) {
        if (token == null || token.isBlank()) {
            throw new RuntimeException("Ödeme bilgisi eksik.");
        }
        Payment payment = paymentRepository.findForUpdateByCheckoutToken(token)
                .orElseThrow(() -> new RuntimeException("Ödeme kaydı bulunamadı."));

        // Zaten ödenmişse (callback + webhook ikisi de gelmiş olabilir) süreyi tekrar ekleme
        if (payment.getStatus() == Payment.Status.PAID) {
            return payment;
        }

        Options options = options();
        RetrieveCheckoutFormRequest req = new RetrieveCheckoutFormRequest();
        req.setLocale(Locale.TR.getValue());
        req.setToken(token);
        CheckoutForm result = CheckoutForm.retrieve(req, options);

        boolean paid = "success".equals(result.getStatus())
                && "SUCCESS".equals(result.getPaymentStatus())
                && result.verifySignature(options.getSecretKey())
                && result.getPaidPrice() != null
                && result.getPaidPrice().compareTo(payment.getAmount()) >= 0;

        if (paid) {
            payment.setStatus(Payment.Status.PAID);
            payment.setOdemeZamani(LocalDateTime.now());
            payment.setProviderRef(result.getPaymentId());
            payment.setCardLast4(result.getLastFourDigits());

            User user = payment.getUser();
            LocalDateTime start = user.isPremium() ? user.getPremiumUntil() : LocalDateTime.now();
            user.setPremiumUntil(start.plusDays(payment.getPlan().getDays()));
            userRepository.save(user);
            payment.setFailureReason(null);
        } else if (!finalizeFailure) {
            return payment;
        } else {
            payment.setStatus(Payment.Status.FAILED);
            String reason = result.getErrorMessage();
            payment.setFailureReason(reason != null && !reason.isBlank() ? reason : "Ödeme tamamlanamadı.");
        }
        return paymentRepository.save(payment);
    }

    // iyzico webhook'u (sunucudan sunucuya). Gövdeye güvenmeyiz: sadece token'ı alıp sonucu iyzico'dan SORARIZ.
    @Transactional
    public void handleWebhook(Map<String, Object> body, String signature) {
        if (!verifyWebhookSignature(body, signature)) {
            throw new SecurityException("Webhook imzası geçersiz.");
        }
        String token = str(body.get("token"));
        if (!"SUCCESS".equals(str(body.get("status"))) || token.isEmpty()) return;
        if (paymentRepository.findByCheckoutToken(token).isEmpty()) return; // bizim kaydımız değil
        completeCheckout(token, false);
    }

    // İmza: HMAC-SHA256(key=secret, secret + iyziEventType + iyziPaymentId + token + paymentConversationId + status) -> HEX
    private boolean verifyWebhookSignature(Map<String, Object> b, String signature) {
        if (signature == null || signature.isBlank()) {
            if (webhookRequireSignature) return false;
            log.warn("Webhook imzasız geldi; sonuç iyzico'dan sorgulanarak doğrulanacak.");
            return true;
        }
        try {
            String data = secretKey + str(b.get("iyziEventType")) + str(b.get("iyziPaymentId"))
                    + str(b.get("token")) + str(b.get("paymentConversationId")) + str(b.get("status"));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            StringBuilder hex = new StringBuilder();
            for (byte x : mac.doFinal(data.getBytes(StandardCharsets.UTF_8))) hex.append(String.format("%02x", x));
            return MessageDigest.isEqual(hex.toString().getBytes(StandardCharsets.UTF_8),
                    signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    // Yarım kalan (bekleyen) ödeme. 30 dakikadan eskiyse iyzico formu da dolmuştur, otomatik iptal edilir.
    public Payment getPending(Long userId) {
        Payment latest = null;
        for (Payment p : paymentRepository.findByUserIdAndStatus(userId, Payment.Status.PENDING)) {
            if (p.getCreatedAt().isBefore(LocalDateTime.now().minusMinutes(30))) {
                p.setStatus(Payment.Status.CANCELED);
                p.setFailureReason("Süre doldu");
                paymentRepository.save(p);
            } else if (latest == null || p.getCreatedAt().isAfter(latest.getCreatedAt())) {
                latest = p;
            }
        }
        return latest;
    }

    public void cancelPending(Long userId, String reason) {
        for (Payment p : paymentRepository.findByUserIdAndStatus(userId, Payment.Status.PENDING)) {
            p.setStatus(Payment.Status.CANCELED);
            p.setFailureReason(reason);
            paymentRepository.save(p);
        }
    }

    // Yönetici: kullanıcıya gün ekle (days>0) veya premium'u kaldır (days<=0). İade / test için.
    @Transactional
    public User adminSetPremium(Long userId, int days) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
        if (days <= 0) {
            user.setPremiumUntil(null);
        } else {
            LocalDateTime start = user.isPremium() ? user.getPremiumUntil() : LocalDateTime.now();
            user.setPremiumUntil(start.plusDays(days));
        }
        return userRepository.save(user);
    }

    @Value("${app.iade-suresi-saat:1}")
    private int iadeSuresiSaat;

    // Üyelik iptali: süre dolmadan yapılabilir. Sadece alımdan sonraki iade süresi içindeki ödemeler iade edilir.
    @Transactional
    public String uyelikIptal(Long userId, String ip) {
        User user = userRepository.findForUpdate(userId).orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı!"));
        if (!user.isPremium()) throw new RuntimeException("Aktif bir Premium üyeliğin yok.");

        LocalDateTime sinir = LocalDateTime.now().minusHours(iadeSuresiSaat);
        int iadeEdilen = 0, basarisiz = 0;
        for (Payment p : paymentRepository.findByUserIdAndStatus(userId, Payment.Status.PAID)) {
            if (p.getIadeZamani() != null || p.getOdemeZamani() == null || p.getOdemeZamani().isBefore(sinir)) continue;
            CreateCancelRequest req = new CreateCancelRequest();
            req.setLocale(Locale.TR.getValue());
            req.setPaymentId(p.getProviderRef());
            req.setIp(ip);
            Cancel sonuc = Cancel.create(req, options());
            if ("success".equals(sonuc.getStatus())) {
                p.setIadeZamani(LocalDateTime.now());
                paymentRepository.save(p);
                user.setPremiumUntil(user.getPremiumUntil().minusDays(p.getPlan().getDays()));
                iadeEdilen++;
            } else {
                log.error("İade başarısız, ödeme {}: {}", p.getId(), sonuc.getErrorMessage());
                basarisiz++;
            }
        }
        // İade hakkı olan bir ödeme iade edilemediyse üyeliği kapatma, kullanıcı hakkını kaybetmesin
        if (basarisiz > 0) {
            userRepository.save(user);
            return "İade şu an yapılamadı, üyeliğin iptal edilmedi. Tekrar dene veya destekle iletişime geç.";
        }
        user.setPremiumUntil(null);
        userRepository.save(user);
        cancelPending(userId, "Üyelik iptal edildi");
        return iadeEdilen > 0 ? "Üyeliğin iptal edildi, ödemen kartına iade edildi."
                : "Üyeliğin iptal edildi. İade süresi geçtiği için ücret iadesi yapılmadı.";
    }

    public List<Payment> getHistory(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
