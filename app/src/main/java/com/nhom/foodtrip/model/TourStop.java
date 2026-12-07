package com.nhom.foodtrip.model;

import java.io.Serializable;

/** Ánh xạ 1 dòng của bảng tour_stops (điểm dừng trong lịch trình). visitTime là millis. */
public class TourStop implements Serializable {
    private long id;
    private long tourId;
    private long restaurantId;
    private long visitTime;
    private String note;

    public TourStop() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getTourId() { return tourId; }
    public void setTourId(long tourId) { this.tourId = tourId; }

    public long getRestaurantId() { return restaurantId; }
    public void setRestaurantId(long restaurantId) { this.restaurantId = restaurantId; }

    public long getVisitTime() { return visitTime; }
    public void setVisitTime(long visitTime) { this.visitTime = visitTime; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
