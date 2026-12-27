package com.example.udaraku.core.model;

/**
 * Single hourly forecast entry produced by the Open-Meteo Air Quality API.
 */
public class HourlyForecastPoint {
    private String timeIso;
    private int aqi;
    private double pm25;
    private double pm10;
    private double ozone;

    public HourlyForecastPoint() {
    }

    public HourlyForecastPoint(String timeIso, int aqi, double pm25, double pm10, double ozone) {
        this.timeIso = timeIso;
        this.aqi = aqi;
        this.pm25 = pm25;
        this.pm10 = pm10;
        this.ozone = ozone;
    }

    public String getTimeIso() {
        return timeIso;
    }

    public void setTimeIso(String timeIso) {
        this.timeIso = timeIso;
    }

    public int getAqi() {
        return aqi;
    }

    public void setAqi(int aqi) {
        this.aqi = aqi;
    }

    public double getPm25() {
        return pm25;
    }

    public void setPm25(double pm25) {
        this.pm25 = pm25;
    }

    public double getPm10() {
        return pm10;
    }

    public void setPm10(double pm10) {
        this.pm10 = pm10;
    }

    public double getOzone() {
        return ozone;
    }

    public void setOzone(double ozone) {
        this.ozone = ozone;
    }
}
