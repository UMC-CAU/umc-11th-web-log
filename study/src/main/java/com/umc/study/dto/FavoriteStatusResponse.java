package com.umc.study.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FavoriteStatusResponse(@JsonProperty("isFavorite") boolean isFavorite) {}
