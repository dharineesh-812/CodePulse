package com.codepulse.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthServiceApplicationTests {

    @Test
    void servicePackageNameMatchesConvention() {
        assertEquals("com.codepulse.auth", AuthServiceApplication.class.getPackageName());
    }
}
