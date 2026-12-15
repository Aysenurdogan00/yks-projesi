package com.example.deneme1.model;

import jakarta.persistence.*;

@Entity
@Table(name = "topics")
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Long getId() {
        return id;
    }

    public Topic() {
    }

    public Topic(Long id, String name, Subject subject) {
        this.id = id;
        this.name = name;
        this.subject = subject;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    @Column(nullable = false)
    private String name; // Örn: Türev, İntegral, Newton Yasaları

    @ManyToOne
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject; // Konunun ait olduğu ders
}