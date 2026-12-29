# Canlıya alma rehberi

## 0) Kod dışı şartlar (bunlar olmadan canlı ödeme alınamaz)
1. **Vergi mükellefiyeti / işletme.** iyzico üye işyeri başvurusu için şahıs işletmesi veya şirket gerekir (vergi levhası, IBAN vb.). Öğrenci olarak bireysel hesapla canlı ödeme alınamaz.
2. **iyzico üye işyeri başvurusu** (https://merchant.iyzipay.com) onaylanınca **canlı** API Key / Secret Key verilir. Sandbox anahtarları canlıda çalışmaz.
3. **Alan adı + HTTPS.** Kamera/mikrofon ve iyzico callback'i için şart.
4. **Yasal sayfalar:** `static/legal.html` içindeki `[...]` alanlarını doldur, hukukçuya kontrol ettir. iyzico başvurusunda bu sayfalar istenir.
5. **Fatura (e-arşiv / e-fatura)** sürecini muhasebecinle belirle.

## 1) Sunucu ve ortam değişkenleri
Uygulamayı `prod` profiliyle çalıştır:

    SPRING_PROFILES_ACTIVE=prod
    APP_BASE_URL=https://www.siteadi.com          # sonda / yok
    DB_URL=jdbc:mysql://HOST:3306/yks_db?useSSL=true&serverTimezone=UTC
    DB_USERNAME=...   DB_PASSWORD=...             # root KULLANMA, yetkisi kısıtlı bir kullanıcı aç
    IYZICO_API_KEY=...    IYZICO_SECRET_KEY=...   # CANLI anahtarlar
    IYZICO_WEBHOOK_REQUIRE_SIGNATURE=false        # 3. adımdan sonra true
    # Şifre sıfırlama e-postası için SMTP (CANLIDA ZORUNLU). Gmail örneği: 2 adımlı doğrulama + "uygulama şifresi"
    SPRING_MAIL_HOST=smtp.gmail.com   SPRING_MAIL_PORT=587
    SPRING_MAIL_USERNAME=adres@gmail.com   SPRING_MAIL_PASSWORD=uygulama-sifresi   MAIL_FROM=adres@gmail.com

Derleme: `./mvnw clean package` → `java -jar target/deneme1-*.jar`

## 2) Nginx (HTTPS sonlandırma) örneği

    server {
        listen 443 ssl;
        server_name www.siteadi.com;
        # sertifika: certbot --nginx -d www.siteadi.com
        location / {
            proxy_pass http://127.0.0.1:8081;
            proxy_set_header Host $host;
            proxy_set_header X-Forwarded-For $remote_addr;   # üstüne EKLEME değil, ez (hız sınırı sahte IP ile atlatılamasın)
            proxy_set_header X-Forwarded-Proto https;
        }
    }
    server { listen 80; server_name www.siteadi.com; return 301 https://$host$request_uri; }

## 3) iyzico panelinde
- **Ayarlar → Üye İşyeri Ayarları → Bildirimler (Webhook):** `https://www.siteadi.com/api/premium/webhook` adresini gir (HTTPS zorunlu).
- Webhook imzasının (X-IYZ-SIGNATURE-V3) hesabında aktif edilmesi için entegrasyon@iyzico.com'a yaz. Aktif olunca `IYZICO_WEBHOOK_REQUIRE_SIGNATURE=true` yap.

## 4) İlk yayın kontrolü
- [ ] İlk admin: siteden kayıt ol, sonra MySQL'de `UPDATE users SET role='ADMIN' WHERE email='senin@mailin';` (kayıt ekranından ADMIN olunamaz)
- [ ] Eski/sandbox test verilerini temizle (`payments`, test kullanıcıları)
- [ ] Küçük tutarlı (örn. 1 ₺ ayrı bir test planı) gerçek kartla uçtan uca dene; ödeme sonrası Premium açıldı mı, geçmişte görünüyor mu, iyzico panelinde işlem var mı
- [ ] Ödeme yapıp sekmeyi kapat: webhook ile Premium yine de açılıyor mu
- [ ] Kötü senaryo: reddedilen kart, ödeme sayfasından vazgeçme
- [ ] MySQL için günlük yedek
- [ ] `application.properties` içindeki geliştirme şifresini repoya koyma

## 5) Sonrası
- İade: iyzico panelinden yap, ardından o kullanıcının `premium_until` değerini elle düzelt.
- Fiyatlar: `PremiumPlan.java`

## 6) Mobil uygulama için notlar
- **Mağaza kuralları:** Apple App Store ve Google Play, uygulama içinde satılan dijital içerik/abonelikler için genelde kendi ödeme sistemlerini (uygulama içi satın alma) zorunlu tutar; iyzico gibi harici kart ödemesi reddedilebilir. Mobil yayından ÖNCE güncel mağaza politikalarını kontrol et. Sadece web sitesinde satış yapıp uygulamada giriş yapan kullanıcıya içeriği açmak da bir seçenek, ama o da mağaza kurallarına tabi.
- **Oturum:** Bu proje çerez tabanlı oturum (JSESSIONID) kullanır; tarayıcı/WebView'da sorunsuz çalışır. Yerel (native) uygulama yazılacaksa çerezleri saklayan bir HTTP istemcisi gerekir ya da girişi token (JWT) tabanlı yapmak gerekir.
- WebView ile siteyi sarmalamak (Capacitor/TWA) en az değişiklik isteyen yoldur; kamera için sitenin HTTPS olması şart.
