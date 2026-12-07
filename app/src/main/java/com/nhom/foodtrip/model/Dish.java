package com.nhom.foodtrip.model;

import java.io.Serializable;

/** Ánh xạ 1 dòng của bảng dishes (món đặc sản của điểm đến). */
public class Dish implements Serializable {
    private long id;
    private long destinationId;
    private String name;
    private String description;
    private String image;
    private String priceHint;

    public Dish() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getDestinationId() { return destinationId; }
    public void setDestinationId(long destinationId) { this.destinationId = destinationId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public String getPriceHint() { return priceHint; }
    public void setPriceHint(String priceHint) { this.priceHint = priceHint; }
}
