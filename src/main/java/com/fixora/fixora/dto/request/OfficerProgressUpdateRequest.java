package com.fixora.fixora.dto.request;

import com.fixora.fixora.enums.AttachmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class OfficerProgressUpdateRequest {

    @NotBlank(message = "Progress remarks are required.")
    @Size(min = 5, max = 500, message = "Progress remarks must be between 5 and 500 characters.")
    private String remarks;

    private AttachmentType attachmentType = AttachmentType.OFFICER_UPDATE;

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public AttachmentType getAttachmentType() {
        return attachmentType;
    }

    public void setAttachmentType(AttachmentType attachmentType) {
        this.attachmentType = attachmentType;
    }
}
