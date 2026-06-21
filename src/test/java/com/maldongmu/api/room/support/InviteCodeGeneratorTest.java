package com.maldongmu.api.room.support;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InviteCodeGeneratorTest {

    private final InviteCodeGenerator inviteCodeGenerator = new InviteCodeGenerator();

    @Test
    void generateReturnsEightCharacterCodeFromAllowedCharset() {
        String inviteCode = inviteCodeGenerator.generate();

        assertEquals(8, inviteCode.length());
        assertTrue(inviteCode.chars().allMatch(ch -> "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".indexOf(ch) >= 0));
        assertFalse(inviteCode.contains("O"));
        assertFalse(inviteCode.contains("0"));
        assertFalse(inviteCode.contains("I"));
        assertFalse(inviteCode.contains("1"));
    }

    @Test
    void generateProducesVariedCodes() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            codes.add(inviteCodeGenerator.generate());
        }

        assertTrue(codes.size() > 1);
    }
}
