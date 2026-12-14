package com.example.foundit;

public class Item {
    private final int id;
    private final String name;
    private final String description;
    private final String category;
    private final String date;
    private final String location;
    private final String type;
    private final String photo;
    private final double latitude;
    private final double longitude;
    private final boolean returned;

    public Item(int id, String name, String description, String category, String date,
                String location, String type, String photo,
                double latitude, double longitude, boolean returned) {
        this(id, name, description, category, date, location, type, photo,
                latitude, longitude, returned, null);
    }

    public Item(int id, String name, String description, String category, String date,
                String location, String type, String photo,
                double latitude, double longitude, boolean returned, String contact) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.date = date;
        this.location = location;
        this.type = type;
        this.photo = photo;
        this.latitude = latitude;
        this.longitude = longitude;
        this.returned = returned;
        this.contact = contact;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
    public String getLocation() { return location; }
    public String getType() { return type; }
    public String getPhoto() { return photo; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isReturned() { return returned; }

    public boolean hasCoordinates() {
        return latitude != 0 || longitude != 0;
    }
    public static final String[] CATEGORIES =
            {"Bags", "Electronics", "Keys", "Documents", "Clothing", "Other"};
    private final String contact;

    public String getContact() { return contact; }
}