package com.coresolution.csm.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.coresolution.csm.serivce.CsmAuthService;

/**
 * POST /counsel/inpatient/save: when the institution's table rejects a second journal for the same patient
 * (unique key on the name hash), the user is told why instead of a generic error.
 */
class PageControllerInpatientDuplicateTest {

    private static void set(Object target, String name, Object value) throws Exception {
        Field f = PageController.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private Map<String, Object> save(RuntimeException insertFailure) throws Exception {
        PageController controller = new PageController();
        CsmAuthService cs = mock(CsmAuthService.class);
        when(cs.insertCounselData(any())).thenThrow(insertFailure);
        set(controller, "cs", cs);
        set(controller, "transactionTemplate", new TransactionTemplate() {
            @Override
            public <T> T execute(TransactionCallback<T> action) {
                TransactionStatus status = new SimpleTransactionStatus();
                return action.doInTransaction(status);
            }
        });
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/counsel/inpatient/save");
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("inst", "HSFH");
        request.setSession(session);
        return controller.designCounselInpatientSave(request, session);
    }

    @Test
    void duplicateJournal_tellsTheUserToOpenTheExistingOne() throws Exception {
        Map<String, Object> res = save(new DuplicateKeyException(
                "Duplicate entry 'x' for key 'counsel_data_HSFH.uq_hash_counselat'"));
        assertThat(res.get("ok")).isEqualTo(false);
        assertThat((String) res.get("error")).contains("이미 있어").contains("기존 일지");
    }

    @Test
    void otherFailures_keepTheGenericMessage() throws Exception {
        Map<String, Object> res = save(new IllegalStateException("boom"));
        assertThat(res.get("ok")).isEqualTo(false);
        assertThat(res.get("error")).isEqualTo("저장 중 오류가 발생했습니다.");
    }
}
