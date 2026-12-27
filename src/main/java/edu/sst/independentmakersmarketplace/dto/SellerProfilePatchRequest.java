package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.*;

import java.util.List;

public class SellerProfilePatchRequest {
    @Size(min = 2, max = 100)
    private String shopName;

    @Email @Size(min = 1, max = 254)
    private String email;

    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;

    public String shopName() {
        return shopName;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setShopName(String shopName) {
        this.shopName = shopName.strip();
    }

    public String email() {
        return email;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setEmail(String email) {
        this.email = email.strip();
    }

    public String description() {
        return description;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setDescription(String description) {
        this.description = description.strip();
    }

    public List<String> tags() {
        return tags;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setTags(List<String> tags) {
        this.tags = tags.stream().map(tag -> tag == null ? null : tag.strip()).toList();
    }
}
