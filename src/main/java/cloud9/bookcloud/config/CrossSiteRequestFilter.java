package cloud9.bookcloud.config;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Rejects state-changing requests that the browser reports as coming from another site.
 *
 * <p>BookCloud has no login, so there is no session for a classic CSRF token to protect. The risk is
 * a page on another site submitting a form (for example "remove this book") to an instance running on
 * localhost or a private network. Browsers label every request with {@code Sec-Fetch-Site}: writes are
 * accepted when it is {@code same-origin} or {@code none} (a request the user started), or when the
 * header is absent, as it is for API clients such as curl. Reads are never blocked.
 *
 * <p>Runs after {@link SecurityHeadersFilter}, so the rejection still carries the hardening headers.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class CrossSiteRequestFilter extends OncePerRequestFilter {

    private static final Set<String> READ_ONLY_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final Set<String> TRUSTED_SOURCES = Set.of("same-origin", "none");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isCrossSiteWrite(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Cross-site request blocked");
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean isCrossSiteWrite(HttpServletRequest request) {
        if (READ_ONLY_METHODS.contains(request.getMethod())) {
            return false;
        }
        String source = request.getHeader("Sec-Fetch-Site");
        return source != null && !TRUSTED_SOURCES.contains(source.trim().toLowerCase(Locale.ROOT));
    }
}
