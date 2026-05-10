//filters incoming requests to check for valid JWT in the header, setting the authentication context if the token is valid.
//extracts JWT from the request header, validates it, and configures the Spring security context with the user details if the token is valid.

package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.services.UserDetailsServiceImpl;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AuthTokenFilter extends OncePerRequestFilter { //OncePerRequestFilter -> this class will be executed only once per request filter

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    private static final Logger logger = LoggerFactory.getLogger(AuthTokenFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        logger.debug("AuthTokenFilter called for filter: {}", request.getRequestURI()); //to check if this method is being called okay

        try{
            String jwt = parseJwt(request); // to extract jwt
            if(jwt != null && jwtUtils.validateJwtToken(jwt)){
                String username = jwtUtils.getUsernamefromJwtToken(jwt);
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                //create authentication object which will be used to set the authentication context
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                //attach details in the request like IP address, etc to the authentication object
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                //tell spring security about the status of authentication of the user
                SecurityContextHolder.getContext().setAuthentication(authentication);
                logger.debug("Roles from JWT: {}", userDetails.getAuthorities());

            }
        } catch (Exception e){
            logger.error("Cannot set user authentication: {}", e);

        }
        //now tell Spring Security to proceed with the other internal filters in order
        filterChain.doFilter(request, response);

    }

    private String parseJwt(HttpServletRequest request) {
        //String jwt = JwtUtils.getJWTFromHeader(request);
        String jwt = jwtUtils.getJwtFromCookies(request);
        logger.debug("AuthTokenFilter.java : {}", jwt);
        return jwt;

    }
}
