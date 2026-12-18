package cloud9.bookcloud.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;

class CrossSiteRequestFilterTest {

    @ParameterizedTest(name = "{0} with Sec-Fetch-Site={1} blocked={2}")
    @CsvSource(nullValues = "absent", value = {
            "POST,   cross-site,  true",
            "POST,   same-site,   true",
            "DELETE, Cross-Site,  true",
            "PATCH,  cross-site,  true",
            "POST,   same-origin, false",
            "POST,   none,        false",
            "PUT,    absent,      false",
            "GET,    cross-site,  false",
            "HEAD,   cross-site,  false",
    })
    void onlyWritesFromAnotherSiteAreBlocked(String method, String source, boolean blocked) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/books/1/delete");
        if (source != null) {
            request.addHeader("Sec-Fetch-Site", source);
        }

        assertThat(CrossSiteRequestFilter.isCrossSiteWrite(request)).isEqualTo(blocked);
    }
}
