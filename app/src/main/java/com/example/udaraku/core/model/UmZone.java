package com.example.udaraku.core.model;

import androidx.annotation.NonNull;

/**
 * Canonical Universiti Malaya (UM) campus zones shared across Auth, Report, Feed, Alerts, and AI.
 */
public enum UmZone {
    KK1("KK1", "KK1 (Tuanku Abdul Rahman)", "KK1 Reading Room / Indoor Lounge"),
    KK2("KK2", "KK2 (Tuanku Bahiyah)", "KK2 Common Hall"),
    KK3("KK3", "KK3 (Tuanku Kurshiah)", "KK3 Study Area"),
    KK4("KK4", "KK4 (Bestari)", "KK4 Multipurpose Hall"),
    KK5("KK5", "KK5 (Dayasari)", "KK5 Indoor Study Space"),
    KK6("KK6", "KK6 (Ibnu Sina)", "KK6 Student Lounge"),
    KK7("KK7", "KK7 (Za'ba)", "KK7 Reading Room"),
    KK8("KK8", "KK8 (Kinabalu)", "KK8 Common Hall"),
    KK9("KK9", "KK9 (Tun Syed Zahiruddin)", "KK9 Indoor Study Hall"),
    KK10("KK10", "KK10 (Tun Ahmad Zaidi)", "KK10 Common Room"),
    KK11("KK11", "KK11 (Ungku Aziz)", "KK11 Reading Room"),
    KK12("KK12", "KK12 (Raja Dr. Nazrin Shah)", "KK12 Indoor Hall"),
    KK13("KK13", "KK13", "KK13 Indoor Study Lounge"),
    FSKTM("FSKTM", "FSKTM (Faculty of Computer Science & IT)", "FSKTM Air-Conditioned Labs / MicroLab"),
    MAIN_LIBRARY("MAIN_LIBRARY", "UM Main Library", "Main Library Quiet Reading Floors"),
    TASIK_VARSITI("TASIK_VARSITI", "Tasik Varsiti", "UM Sports Centre Indoor Hall"),
    KOMPLEKS_PERDANASISWA("KPS", "Kompleks Perdanasiswa (KPS)", "KPS Indoor Concourse"),
    DTC("DTC", "Dewan Tunku Canselor (DTC)", "Main Library / Indoor Lecture Halls"),
    FACULTY_OF_SCIENCE("FS", "Faculty of Science", "Faculty of Science Indoor Atrium"),
    FACULTY_OF_ENGINEERING("FK", "Faculty of Engineering", "Engineering Indoor Study Rooms"),
    UM_SPORT_CENTRE("SPORTS", "UM Sports Centre", "Indoor Badminton / Squash Courts"),
    UMMC("UMMC", "PPUM / Faculty of Medicine", "Medical Library / Indoor Concourse");

    private final String id;
    private final String displayName;
    private final String indoorAlternative;

    UmZone(@NonNull String id, @NonNull String displayName, @NonNull String indoorAlternative) {
        this.id = id;
        this.displayName = displayName;
        this.indoorAlternative = indoorAlternative;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    @NonNull
    public String getIndoorAlternative() {
        return indoorAlternative;
    }

    @NonNull
    public static UmZone fromId(String id) {
        if (id != null) {
            for (UmZone zone : values()) {
                if (zone.id.equalsIgnoreCase(id)) {
                    return zone;
                }
            }
        }
        return FSKTM;
    }
}
