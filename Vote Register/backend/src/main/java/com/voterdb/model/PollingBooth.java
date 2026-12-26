package com.voterdb.model;

/**
 * Represents a row in the polling_booths table.
 */
public class PollingBooth {
    private int boothId;
    private String boothName;
    private String location;
    private int constituencyId;
    private String constituencyName; // populated by JOIN queries for display
    private int capacity;

    public PollingBooth() {
    }

    public PollingBooth(String boothName, String location, int constituencyId, int capacity) {
        this.boothName = boothName;
        this.location = location;
        this.constituencyId = constituencyId;
        this.capacity = capacity;
    }

    public PollingBooth(int boothId, String boothName, String location, int constituencyId, int capacity) {
        this.boothId = boothId;
        this.boothName = boothName;
        this.location = location;
        this.constituencyId = constituencyId;
        this.capacity = capacity;
    }

    public int getBoothId() {
        return boothId;
    }

    public void setBoothId(int boothId) {
        this.boothId = boothId;
    }

    public String getBoothName() {
        return boothName;
    }

    public void setBoothName(String boothName) {
        this.boothName = boothName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getConstituencyId() {
        return constituencyId;
    }

    public void setConstituencyId(int constituencyId) {
        this.constituencyId = constituencyId;
    }

    public String getConstituencyName() {
        return constituencyName;
    }

    public void setConstituencyName(String constituencyName) {
        this.constituencyName = constituencyName;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    @Override
    public String toString() {
        return String.format("PollingBooth{id=%d, name='%s', location='%s', constituencyId=%d, capacity=%d}",
            boothId, boothName, location, constituencyId, capacity);
    }
}
