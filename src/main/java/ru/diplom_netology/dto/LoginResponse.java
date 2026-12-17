package ru.diplom_netology.dto;

import lombok.*;
import com.fasterxml.jackson.annotation.JsonProperty;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LoginResponse {
    @JsonProperty("auth-token")
    private String authToken;
}
