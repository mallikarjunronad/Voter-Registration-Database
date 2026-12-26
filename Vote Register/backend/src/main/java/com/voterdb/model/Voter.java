package com.voterdb.model;

import java.time.LocalDate;
import java.time.Period;

/**
 * Represents a row in the voters table.
 */
public class Voter {
    private int voterId;
    private String voterCardNo;
    private String fullName;
    private LocalDate dob;
    private String gender;           // 'Male', 'Female', 'Other'
    private String address;
    private String phone;
    private int constituencyId;
    private String constituencyName; // populated by JOIN queries for display
    private Integer boothId;         // nullable because ON DELETE SET NULL
    private String boothName;        // populated by JOIN queries for display
    private LocalDate registeredOn;
    private String status;           // 'Active', 'Inactive'

    public Voter() {
    }

    public Voter(String voterCardNo, String fullName, LocalDate dob, String gender,
                 String address, String phone, int constituencyId, Integer boothId, String status) {
        this.voterCardNo = voterCardNo;
        this.fullName = fullName;
        this.dob = dob;
        this.gender = gender;
        this.address = address;
        this.phone = phone;
        this.constituencyId = constituencyId;
        this.boothId = boothId;
        this.status = status;
    }

    public int getAge() {
        if (dob == null) {
            return 0;
        }
        return Period.between(dob, LocalDate.now()).getYears();
    }

    public int getVoterId() {
        return voterId;
    }

    public void setVoterId(int voterId) {
        this.voterId = voterId;
    }

    public String getVoterCardNo() {
        return voterCardNo;
    }

    public void setVoterCardNo(String voterCardNo) {
        this.voterCardNo = voterCardNo;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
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

    public Integer getBoothId() {
        return boothId;
    }

    public void setBoothId(Integer boothId) {
        this.boothId = boothId;
    }

    public String getBoothName() {
        return boothName;
    }

    public void setBoothName(String boothName) {
        this.boothName = boothName;
    }

    public LocalDate getRegisteredOn() {
        return registeredOn;
    }

    public void setRegisteredOn(LocalDate registeredOn) {
        this.registeredOn = registeredOn;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return String.format("Voter{id=%d, card='%s', name='%s', dob=%s, gender='%s', constituencyId=%d, boothId=%s, status='%s'}",
            voterId, voterCardNo, fullName, dob, gender, constituencyId, boothId, status);
    }
}
