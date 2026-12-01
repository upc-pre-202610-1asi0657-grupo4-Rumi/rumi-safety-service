package com.rumi.safety.infrastructure.web;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The user that rumi-api-gateway forwards in X-User-Id, X-Role and X-Building-Id after validating the JWT. The rules
 * of T11 (the same in every service):
 * <ul>
 *   <li>no identity, or a malformed one: 401 (the resolver);</li>
 *   <li>a building named by the request (query or body) that is not in the token: 403, checked before reading the
 *       database, so the answer does not tell whether the building exists;</li>
 *   <li>only ADMINISTRATOR and RESIDENT reach buildings (403 for any other role, such as a future
 *       PLATFORM_ADMIN).</li>
 * </ul>
 * The evacuation plan is read by the members of the building; each one submits its own checklist (the user comes
 * from X-User-Id, never from the body). Only the administrator of the building reads the checklists of its
 * residents.
 */
record GatewayUser(UUID userId, String role, Set<UUID> buildingIds) {

    static final String USER_ID_HEADER = "X-User-Id";
    static final String ROLE_HEADER = "X-Role";
    static final String BUILDING_IDS_HEADER = "X-Building-Id";
    static final String ADMINISTRATOR = "ADMINISTRATOR";
    static final String RESIDENT = "RESIDENT";

    GatewayUser {
        buildingIds = Set.copyOf(buildingIds);
    }

    static GatewayUser from(String userIdHeader, String roleHeader, String buildingIdsHeader) {
        return new GatewayUser(parseUserId(userIdHeader), roleHeader == null ? "" : roleHeader.trim(),
                parseBuildingIds(buildingIdsHeader));
    }

    /** Only ADMINISTRATOR and RESIDENT reach the safety data of buildings. */
    void requireBuildingRole() {
        if (!ADMINISTRATOR.equals(role) && !RESIDENT.equals(role)) {
            throw new SafetyAccessDeniedException("Only administrators and residents of a building can do this");
        }
    }

    /** An ADMINISTRATOR or RESIDENT of that building: 403 otherwise, without reading the database. */
    void requireMemberOf(UUID buildingId) {
        requireBuildingRole();
        if (!buildingIds.contains(buildingId)) {
            throw new SafetyAccessDeniedException("You do not belong to building " + buildingId);
        }
    }

    /** The ADMINISTRATOR of that building: 403 for its residents, another building or another role. */
    void requireAdministratorOf(UUID buildingId) {
        requireMemberOf(buildingId);
        if (!ADMINISTRATOR.equals(role)) {
            throw new SafetyAccessDeniedException("Only the administrator of building " + buildingId + " can do this");
        }
    }

    private static UUID parseUserId(String header) {
        if (header == null || header.isBlank()) {
            throw new MissingGatewayIdentityException();
        }
        try {
            UUID userId = UUID.fromString(header.trim());
            if (!userId.toString().equalsIgnoreCase(header.trim())) {
                throw new MissingGatewayIdentityException();
            }
            return userId;
        } catch (IllegalArgumentException malformed) {
            throw new MissingGatewayIdentityException();
        }
    }

    private static Set<UUID> parseBuildingIds(String header) {
        if (header == null || header.isBlank()) {
            return Set.of();
        }
        try {
            return Arrays.stream(header.split(","))
                    .map(String::trim)
                    .filter(value -> !value.isEmpty())
                    .map(UUID::fromString)
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IllegalArgumentException malformed) {
            throw new MissingGatewayIdentityException();
        }
    }
}
