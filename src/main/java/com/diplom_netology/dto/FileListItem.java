package com.diplom_netology.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FileListItem {
    private String filename;
    private long size;
}
