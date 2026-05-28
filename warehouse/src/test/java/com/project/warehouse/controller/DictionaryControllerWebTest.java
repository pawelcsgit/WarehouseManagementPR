package com.project.warehouse.controller;

import com.project.warehouse.shared.dictionary.api.DictionaryController;
import com.project.warehouse.shared.dictionary.dto.DictionaryItemResponse;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.shared.dictionary.application.DictionaryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DictionaryController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class DictionaryControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DictionaryService dictionaryService;

    @Test
    void units_shouldReturnDictionaryItems() throws Exception {
        when(dictionaryService.getUnits()).thenReturn(List.of(
                new DictionaryItemResponse("KG", "Kilogram")
        ));

        mockMvc.perform(get("/api/dictionaries/units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("KG"))
                .andExpect(jsonPath("$[0].label").value("Kilogram"));
    }

    @Test
    void alertTypes_shouldReturnDictionaryItems() throws Exception {
        when(dictionaryService.getAlertTypes()).thenReturn(List.of(
                new DictionaryItemResponse("LOW_STOCK", "Niski stan")
        ));

        mockMvc.perform(get("/api/dictionaries/alert-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("LOW_STOCK"));
    }

    @Test
    void movementTypes_shouldReturnDictionaryItems() throws Exception {
        when(dictionaryService.getMovementTypes()).thenReturn(List.of(
                new DictionaryItemResponse("OUT", "Wydanie")
        ));

        mockMvc.perform(get("/api/dictionaries/movement-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("OUT"));
    }

    @Test
    void warehouseDocumentTypes_shouldReturnDictionaryItems() throws Exception {
        when(dictionaryService.getWarehouseDocumentTypes()).thenReturn(List.of(
                new DictionaryItemResponse("PZ", "Przyjecie zewnetrzne")
        ));

        mockMvc.perform(get("/api/dictionaries/warehouse-document-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("PZ"));
    }

    @Test
    void warehouseDocumentStatuses_shouldReturnDictionaryItems() throws Exception {
        when(dictionaryService.getWarehouseDocumentStatuses()).thenReturn(List.of(
                new DictionaryItemResponse("DRAFT", "Szkic")
        ));

        mockMvc.perform(get("/api/dictionaries/warehouse-document-statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("DRAFT"));
    }
}
