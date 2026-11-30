package com.rumi.safety.infrastructure.web;

import static org.mockito.Mockito.when;
import java.util.List;
import com.rumi.safety.SafetyFixtures;
import com.rumi.safety.application.ChecklistApplicationService;
import com.rumi.safety.application.EvacuationApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * T11: the evacuation plan and the checklists only within the buildings of the token (X-Building-Id). Each test was
 * written against the code before the fix and failed there: any plan was readable by anyone, the building of a
 * checklist came from the body unchecked, and a request without identity answered 400 or was served.
 */
@WebMvcTest({EvacuationPlanController.class, ChecklistController.class})
class SafetyAuthorizationTest {

    private static final UUID OWN = SafetyFixtures.BUILDING_ID;
    private static final UUID OTHER = UUID.fromString("9f8e7d6c-5b4a-4392-8170-6f5e4d3c2b1a");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EvacuationApplicationService evacuationService;

    @MockitoBean
    private ChecklistApplicationService checklistService;

    @Test
    void withoutIdentityEveryRouteAnswersUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/evacuation-plans").param("buildingId", OWN.toString()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/checklists/templates/current")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/checklists/responses").contentType(MediaType.APPLICATION_JSON)
                .content(checklist(OWN))).andExpect(status().isUnauthorized());
        verifyNoInteractions(evacuationService, checklistService);
    }

    @Test
    void thePlanOfAnotherBuildingIsForbidden() throws Exception {
        mockMvc.perform(as("RESIDENT", get("/api/v1/evacuation-plans").param("buildingId", OTHER.toString())))
                .andExpect(status().isForbidden());
        mockMvc.perform(as("ADMINISTRATOR", get("/api/v1/evacuation-plans").param("buildingId", OTHER.toString())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(evacuationService);
    }

    @Test
    void aResidentCannotSubmitAChecklistForAnotherBuilding() throws Exception {
        mockMvc.perform(as("RESIDENT", post("/api/v1/checklists/responses"))
                        .contentType(MediaType.APPLICATION_JSON).content(checklist(OTHER)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(checklistService);
    }

    @Test
    void anotherRoleReachesNoBuilding() throws Exception {
        mockMvc.perform(as("PLATFORM_ADMIN", get("/api/v1/evacuation-plans").param("buildingId", OWN.toString())))
                .andExpect(status().isForbidden());
        mockMvc.perform(as("PLATFORM_ADMIN", post("/api/v1/checklists/responses"))
                        .contentType(MediaType.APPLICATION_JSON).content(checklist(OWN)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(evacuationService, checklistService);
    }

    @Test
    void onlyTheAdministratorOfTheBuildingListsItsChecklists() throws Exception {
        when(checklistService.listResponses(OWN, null, null, 100)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/checklists/responses").param("buildingId", OWN.toString()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(as("RESIDENT", get("/api/v1/checklists/responses").param("buildingId", OWN.toString())))
                .andExpect(status().isForbidden());
        mockMvc.perform(as("ADMINISTRATOR", get("/api/v1/checklists/responses").param("buildingId", OTHER.toString())))
                .andExpect(status().isForbidden());
        mockMvc.perform(as("PLATFORM_SUPPORT", get("/api/v1/checklists/responses").param("buildingId", OWN.toString())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(checklistService);

        mockMvc.perform(as("ADMINISTRATOR", get("/api/v1/checklists/responses").param("buildingId", OWN.toString())))
                .andExpect(status().isOk());
    }

    private static MockHttpServletRequestBuilder as(String role, MockHttpServletRequestBuilder request) {
        return request.header("X-User-Id", SafetyFixtures.RESIDENT_ID.toString()).header("X-Role", role)
                .header("X-Building-Id", OWN.toString());
    }

    private static String checklist(UUID buildingId) {
        return "{\"templateId\":\"" + SafetyFixtures.TEMPLATE_ID + "\",\"buildingId\":\"" + buildingId + "\","
                + "\"answers\":[{\"itemId\":\"" + SafetyFixtures.GAS_ITEM_ID + "\",\"checked\":false},"
                + "{\"itemId\":\"" + SafetyFixtures.CRACKS_ITEM_ID + "\",\"checked\":true},"
                + "{\"itemId\":\"" + SafetyFixtures.ELECTRICITY_ITEM_ID + "\",\"checked\":false}]}";
    }
}
