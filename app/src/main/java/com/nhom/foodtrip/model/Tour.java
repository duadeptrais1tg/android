package com.nhom.foodtrip.model;

import java.io.Serializable;

/** Ánh xạ 1 dòng của bảng tours (lịch trình). tourDate là mốc thời gian (millis). */
public class Tour implements Serializable {
    private long id;
    private long userId;
    private String name;
    private long tourDate;

    public Tour() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public long getTourDate() { return tourDate; }
    public void setTourDate(long tourDate) { this.tourDate = tourDate; }
}
