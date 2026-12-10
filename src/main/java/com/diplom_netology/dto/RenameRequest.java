package com.diplom_netology.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RenameRequest {
    @NotBlank private String name;
}
