package com.example.exploreperlis2;

public class Place {
    public String name;
    public double lat;
    public double lng;
    public String category;

    public Place() {}

    public Place(String name, double lat, double lng, String category) {
        this.name = name;
        this.lat = lat;
        this.lng = lng;
        this.category = category;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
