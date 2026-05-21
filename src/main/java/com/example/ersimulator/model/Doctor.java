package com.example.ersimulator.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@Table(name = "doctors")
public class Doctor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String specialization;
    
    // Hekim Yorgunluk Takip Sistemi: Hekimlerin operasyonel enerji seviyelerini, aktif dinlenme durumlarını ve tedavi ettikleri toplam hasta sayısını takip eder.
    private int energyLevel = 100;
    private int patientsTreated = 0;
    private boolean isResting = false;

    // Hekim Müsaitlik Durumu: Hekimin anlık olarak yeni bir hasta kabulüne uygun olup olmadığını belirler.
    private boolean isAvailable = true;

    public Doctor(String name, String specialization) {
        this.name = name;
        this.specialization = specialization;
    }
}
