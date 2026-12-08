// package com.indocampas.indoestate.properties.dto;

// import java.util.List;
// import jakarta.validation.constraints.Min;
// import jakarta.validation.constraints.DecimalMin;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.Size;
// import jakarta.validation.constraints.Pattern;
// import com.indocampas.indoestate.properties.model.Property.BoundaryPoint;

// public record PropertyRequest(
//                 @NotBlank @Size(max = 140) String title,
//                 @NotBlank @Pattern(regexp = "agriculturalLand|housesVillas|apartmentsFlats|residentialPlots|commercial|industrial") String category,
//                 @Size(max = 5000) String description,
//                 @NotBlank String locality,
//                 @DecimalMin("1.0") double areaSqFt,
//                 @Min(1) long askingPrice,
//                 Double latitude,
//                 Double longitude,
//                 List<String> imageUrls,
//                 String sellerName,
//                 String sellerEmail,
//                 String status,
//                 String adminRemarks,
//                 List<BoundaryPoint> boundaryPoints) {
// }

package com.indocampas.indoestate.properties.dto;

import java.util.List;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import com.indocampas.indoestate.properties.model.Property.BoundaryPoint;

public record PropertyRequest(
        @NotBlank @Size(max = 140) String title,
        @NotBlank @Pattern(regexp = "agriculturalLand|housesVillas|apartmentsFlats|residentialPlots|commercial|industrial") String category,
        @Size(max = 5000) String description,
        @NotBlank String locality,
        @DecimalMin("1.0") double areaSqFt,
        @Min(1) long askingPrice,
        Double latitude,
        Double longitude,
        List<String> imageUrls,
        String sellerName,
        String sellerEmail,
        String status,
        String adminRemarks,
        List<BoundaryPoint> boundaryPoints,
        @Pattern(regexp = "SALE|RENT", message = "Listing type must be SALE or RENT") String listingType) {
}
