package com.fixora.fixora.dto.request;

import com.fixora.fixora.enums.ComplaintPriority;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class CreateComplaintRequest {

    @NotBlank(message = "Complaint title is required.")
    @Size(min = 6, max = 150, message = "Title must be between 6 and 150 characters.")
    private String title;

    @NotBlank(message = "Complaint description is required.")
    @Size(min = 20, max = 4000, message = "Description must be between 20 and 4000 characters.")
    private String description;

    @NotNull(message = "Issue category is required.")
    private Long categoryId;

    private ComplaintPriority priority;

    @NotBlank(message = "Location address is required.")
    @Size(min = 5, max = 255, message = "Location address must be between 5 and 255 characters.")
    private String locationAddress;

    @NotBlank(message = "Area or ward is required.")
    @Size(min = 2, max = 120, message = "Area must be between 2 and 120 characters.")
    private String area;

    @Size(max = 160, message = "Landmark must not exceed 160 characters.")
    private String landmark;

    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90.")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90.")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180.")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180.")
    private BigDecimal longitude;

    private Boolean isPublic = Boolean.TRUE;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public ComplaintPriority getPriority() {
        return priority;
    }

    public void setPriority(ComplaintPriority priority) {
        this.priority = priority;
    }

    public String getLocationAddress() {
        return locationAddress;
    }

    public void setLocationAddress(String locationAddress) {
        this.locationAddress = locationAddress;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public Boolean getIsPublic() {
        return isPublic;
    }

    public void setIsPublic(Boolean isPublic) {
        this.isPublic = isPublic;
    }
}
