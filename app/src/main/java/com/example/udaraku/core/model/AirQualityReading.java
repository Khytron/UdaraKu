package com.example.udaraku.core.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot of live and hourly air quality data for Universiti Malaya.
 */
public class AirQualityReading {
    private int aqi;
    private double pm25;
    private double pm10;
    private double ozone;
    private long fetchedAtMillis;
    private boolean fromCache;
    private List<HourlyForecastPoint> hourlyForecast = new ArrayList<>();

    public AirQualityReading() {
    }

    public AirQualityReading(int aqi, double pm25, double pm10, double ozone,
                             long fetchedAtMillis, boolean fromCache,
                             List<HourlyForecastPoint> hourlyForecast) {
        this.aqi = aqi;
        this.pm25 = pm25;
        this.pm10 = pm10;
        this.ozone = ozone;
        this.fetchedAtMillis = fetchedAtMillis;
        this.fromCache = fromCache;
        if (hourlyForecast != null) {
            this.hourlyForecast = hourlyForecast;
        }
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

    public long getFetchedAtMillis() {
        return fetchedAtMillis;
    }

    public void setFetchedAtMillis(long fetchedAtMillis) {
        this.fetchedAtMillis = fetchedAtMillis;
    }

    public boolean isFromCache() {
        return fromCache;
    }

    public void setFromCache(boolean fromCache) {
        this.fromCache = fromCache;
    }

    public List<HourlyForecastPoint> getHourlyForecast() {
        return hourlyForecast;
    }

    public void setHourlyForecast(List<HourlyForecastPoint> hourlyForecast) {
        this.hourlyForecast = hourlyForecast != null ? hourlyForecast : new ArrayList<>();
    }
}
