package com.contentagg.habr.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * DTO representing article author information
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HabrAuthor {

    @JsonProperty("login")
    private String login;

    @JsonProperty("alias")
    private String alias;

    @JsonProperty("fullname")
    private String fullname;

    @JsonProperty("avatarUrl")
    private String avatarUrl;
}
