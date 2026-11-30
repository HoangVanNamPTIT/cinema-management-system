package cms.payment.query;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cms.payment.security.PaymentHttpProblems;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

class PaymentPaginationTest {
    private static final String PATH = "/api/v1/admin/payment-transactions";

    @Test
    void maximumRepresentablePageReturnsEmptyWithoutComputingAnOffset() throws Exception {
        try (var context = context()) {
            var jdbc = context.getBean(JdbcTemplate.class);
            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            when(jdbc.queryForObject("SELECT COUNT(*) FROM payment_transactions", Long.class)).thenReturn(1L);

            mvc.perform(get(PATH).param("page", Long.toString(Long.MAX_VALUE)).param("size", "100"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(Long.MAX_VALUE))
                    .andExpect(jsonPath("$.size").value(100))
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.totalPages").value(1));
            verify(jdbc).queryForObject("SELECT COUNT(*) FROM payment_transactions", Long.class);
            verifyNoMoreInteractions(jdbc);
        }
    }

    @Test
    void bindingOverflowAndOutOfRangeValuesReturnDistinctContractProblems() throws Exception {
        try (var context = context()) {
            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            mvc.perform(get(PATH).param("page", "9223372036854775808"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                    .andExpect(jsonPath("$.code").value("SYS_INVALID_REQUEST"));
            mvc.perform(get(PATH).param("size", "2147483648"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SYS_INVALID_REQUEST"));
            mvc.perform(get(PATH).param("page", Long.toString(Long.MIN_VALUE)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SYS_VALIDATION_FAILED"));
            mvc.perform(get(PATH).param("size", Integer.toString(Integer.MAX_VALUE)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SYS_VALIDATION_FAILED"));
            mvc.perform(get(PATH).param("page", "0x10"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SYS_INVALID_REQUEST"));
            mvc.perform(get(PATH).param("size", ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SYS_INVALID_REQUEST"));
            verifyNoInteractions(context.getBean(JdbcTemplate.class));
        }
    }

    private static AnnotationConfigWebApplicationContext context() {
        var context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(Fixture.class);
        context.refresh();
        clearInvocations(context.getBean(JdbcTemplate.class));
        return context;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({PaymentQueryController.class, PaymentHttpProblems.class})
    static class Fixture {
        @Bean
        JdbcTemplate jdbcTemplate() {
            return mock(JdbcTemplate.class);
        }

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }
    }
}
