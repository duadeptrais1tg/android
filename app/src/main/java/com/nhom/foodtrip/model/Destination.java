package com.nhom.foodtrip.model;

import java.io.Serializable;

/** Ánh xạ 1 dòng của bảng destinations (điểm đến du lịch). */
public class Destination implements Serializable {
    private long id;
    private String name;
    private String province;
    private String description;
    private String image;

    public Destination() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
}
