package com.voterdb.model;

/**
 * Represents a row in the constituencies table.
 */
public class Constituency {
    private int constituencyId;
    private String name;
    private String district;
    private String state;

    public Constituency() {
    }

    public Constituency(String name, String district, String state) {
        this.name = name;
        this.district = district;
        this.state = state;
    }

    public Constituency(int constituencyId, String name, String district, String state) {
        this.constituencyId = constituencyId;
        this.name = name;
        this.district = district;
        this.state = state;
    }

    public int getConstituencyId() {
        return constituencyId;
    }

    public void setConstituencyId(int constituencyId) {
        this.constituencyId = constituencyId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    @Override
    public String toString() {
        return String.format("Constituency{id=%d, name='%s', district='%s', state='%s'}",
            constituencyId, name, district, state);
    }
}
