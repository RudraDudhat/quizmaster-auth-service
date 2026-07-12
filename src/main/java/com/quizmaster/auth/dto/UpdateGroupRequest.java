package com.quizmaster.auth.dto;

import lombok.Data;

@Data
public class UpdateGroupRequest {

    /** null means no change */
    private String name;

    /** null means no change */
    private String description;
}
