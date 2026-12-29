package com.nhom.foodtrip.model;

import java.io.Serializable;

public class Tour implements Serializable {
    private long id;
    private long userId;
    private String name;
    private long tourDate;
    private int rating;
    private String review;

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

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getReview() { return review; }
    public void setReview(String review) { this.review = review; }
}
