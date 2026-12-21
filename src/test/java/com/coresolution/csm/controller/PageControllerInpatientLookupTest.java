package com.coresolution.csm.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import com.coresolution.csm.serivce.CsmAuthService;

/**
 * GET /counsel/inpatient/lookup: journals with the same patient name, looked up by the name hash
 * within the caller's own institution.
 */
class PageControllerInpatientLookupTest {

    private PageController controller;
    private CsmAuthService cs;
    private MockHttpSession session;

    @BeforeEach
    void setUp() throws Exception {
        controller = new PageController();
        cs = mock(CsmAuthService.class);
        Field f = PageController.class.getDeclaredField("cs");
        f.setAccessible(true);
        f.set(controller, cs);
        session = new MockHttpSession();
        session.setAttribute("inst", "HSFH");
    }

    @Test
    void blankName_returnsNothingWithoutQuerying() {
        Map<String, Object> res = controller.designCounselInpatientLookup("   ", 0, session);
        assertThat(res.get("items")).isEqualTo(List.of());
        verifyNoInteractions(cs);
    }

    @Test
    void name_isLookedUpByItsHashInTheSessionInstitution() throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest("홍길동".getBytes(StandardCharsets.UTF_8));
        List<Map<String, Object>> rows = List.of(Map.of("csIdx", 7, "date", "2026-12-21"));
        when(cs.findCounselsByNameHash(eq("HSFH"), any(), anyInt(), anyInt())).thenReturn(rows);

        Map<String, Object> res = controller.designCounselInpatientLookup(" 홍길동 ", 12, session);

        assertThat(res.get("ok")).isEqualTo(true);
        assertThat(res.get("items")).isEqualTo(rows);
        verify(cs).findCounselsByNameHash(eq("HSFH"), eq(hash), eq(12), eq(5));
    }

    @Test
    void notLoggedIn_returnsNothing() {
        Map<String, Object> res = controller.designCounselInpatientLookup("홍길동", 0, new MockHttpSession());
        assertThat(res.get("ok")).isEqualTo(false);
        verifyNoInteractions(cs);
    }
}
