package com.screensidekick.core.auth.dto;

import java.util.UUID;

public record UserProfileDto(
        UUID id,
        String email,
        String username
) {}
