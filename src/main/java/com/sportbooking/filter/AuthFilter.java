package com.sportbooking.filter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sportbooking.model.Role;
import com.sportbooking.util.SessionUser;   // adjust to where SessionUser lives

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebFilter("/*")
public class AuthFilter implements Filter {

    // Exact public pages (guests can access)
    private static final Set<String> PUBLIC_EXACT = Set.of(
            "/", "/home", "/login", "/logout", "/register", "/about", "/contact", "/faqs_public", "/policy");

    // Public prefixes (guest can access)
    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/static/", "/css/", "/js/", "/images/", "/pub/");

    // /admin/ prefixes will only allow admin to access
    private static final Map<String, Role> PROTECTED = Map.of("/admin/", Role.ADMIN);

    // any other pages will only be accessed by user
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getServletPath();
        if (req.getPathInfo() != null) {
            path += req.getPathInfo();
        }

        // No session, or an unknown role value, means GUEST
        Role role = SessionUser.getRole(req);

        // Make the role available to JSPs (${currentRole})
        req.setAttribute("currentRole", role);

        Role required = requiredRole(path);

        if (role.atLeast(required)) {
            // Stop browsers caching protected pages (back button after logout)
            if (required != Role.GUEST) {
                resp.setHeader("Cache-Control", "no-store");
            }
            chain.doFilter(request, response);
            return;
        }

        if (role == Role.GUEST) {
            // Not logged in: send to login, remembering where they were going
            String next = path + (req.getQueryString() != null ? "?" + req.getQueryString() : "");
            resp.sendRedirect(req.getContextPath() + "/login?next="
                    + URLEncoder.encode(next, StandardCharsets.UTF_8));
        } else {
            // Logged in but not allowed (e.g. a USER requesting /admin/)
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    private Role requiredRole(String path) {
        if (PUBLIC_EXACT.contains(path)) {		//is a public page
            return Role.GUEST;
        }
        for (String prefix : PUBLIC_PREFIXES) {	//have public prefixes
            if (path.startsWith(prefix)) {
                return Role.GUEST;
            }
        }
        for (Map.Entry<String, Role> e : PROTECTED.entrySet()) {	//is an admin page
        	String prefix = e.getKey();                      		// exact path value "/admin/"
            String bare = prefix.substring(0, prefix.length() - 1); // path value minus last character "/admin"
            if (path.equals(bare) || path.startsWith(prefix)) {
                return e.getValue();
            }
        }
        return Role.USER;   // anything unlisted is user only page
    }
}