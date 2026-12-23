package com.codepulse.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CoreServiceApplicationTests {

    @Test
    void servicePackageNameMatchesConvention() {
        assertEquals("com.codepulse.core", CoreServiceApplication.class.getPackageName());
    }
}
