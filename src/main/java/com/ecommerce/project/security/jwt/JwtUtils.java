//this file contains utility methods for generating, parsing, and validating JWTs.
//includes generating a token from the username, validating a JWT, and extracting the token from the username

package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.services.UserDetailsImpl;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${spring.app.jwtExpirationMs}")
    private long jwtExpirationMs; //expiration of jwt in milliseconds; initialized in properties file

    @Value("${spring.app.jwtSecret}")
    private String jwtSecret; //initialized in properties file

    @Value("${spring.ecom.app.jwtCookieName}")
    private String jwtCookie;

    //Getting JWT from header
//    public static String getJWTFromHeader(HttpServletRequest request){ //returns jwt in string format
//        String bearerToken = request.getHeader("Authorization");
//        logger.debug("Authorization Header: {}", bearerToken);
//        if(bearerToken != null && bearerToken.startsWith("Bearer ")){
//            return bearerToken.substring(7); //removes 'bearer' prefix and
//        }
//        return null;
//    }

    //extracts jwt token from the browser cookie using the cookie name (jwtCookie) if it exists, else returns null
    public String getJwtFromCookies(HttpServletRequest request){
        Cookie cookie = WebUtils.getCookie(request, jwtCookie);
        if(cookie != null){
            return cookie.getValue(); //returns the jwt
        } else{
            return null; //no jwt found in cookie
        }
    }

    public ResponseCookie generateJwtCookie(UserDetailsImpl userPrincipal){
        String jwt = generateTokenFromUsername(userPrincipal.getUsername());
        ResponseCookie cookie = ResponseCookie.from(jwtCookie, jwt)
                .path("/api") //path where the cookie is valid -> limits the cookie access to /api routes
                .maxAge(24 * 60 * 60) //cookie is valid for 1 day
                .httpOnly(false) //allows javascript access to the cookie
                .build();
        return cookie;
    }

    public ResponseCookie getCleanJwtCookie(){
        ResponseCookie cookie = ResponseCookie.from(jwtCookie, null)
                .path("/api") //path where the cookie is valid -> limits the cookie access to /api routes
                .build();
        return cookie;
    }

    //Generating token from Username
    public String generateTokenFromUsername(String username){
        //String username = userDetails.getUsername();
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(new Date().getTime()+jwtExpirationMs))
                .signWith(key()) //important step: sign the token with secretkey generated in the generating key step below: token is legit and wasnt tampered with
                .compact(); //finishes the build and returns the token in compact string format

    }

    //getting username from jwt token: reverse of the previous method
    public String getUsernamefromJwtToken(String token){
        return Jwts.parser() //parser to read jwt
                .verifyWith((SecretKey) key()) //verifying token signature to see that key is legit and hasnt been tampered with
                .build() //to build the parser
                .parseSignedClaims(token) //this will parse the jwt and extract the claims; claims is the data inside (generated in the above method)
                .getPayload() //actual content or payload of the token
                .getSubject(); //will get the subject field from the payload (usually the username)
    }

    //generating signing key
    public Key key(){
        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(jwtSecret)); //will decode the base64 secret key into bytes

    }

    //validate jwt token
    public boolean validateJwtToken(String authToken){
        try{
            System.out.println("Validate");
            //to parse/decode and verify the jwt token with the secret key that we have (variable jwtSecret)
            Jwts.parser().verifyWith((SecretKey) key()).build().parseSignedClaims(authToken);
            return true;
        } catch (MalformedJwtException exception){
            logger.error("Invalid JWT token: {}", exception.getMessage());
        }
        catch ( ExpiredJwtException exception){
            logger.error("JWT token is expired: {}", exception.getMessage());

        }
        catch (UnsupportedJwtException exception){
            logger.error("JWT token is unsupported: {}",exception.getMessage());
        }
        catch (IllegalArgumentException exception){
            logger.error("JWT claims String is empty: {}", exception.getMessage());
        }
        return false;
    }
}
