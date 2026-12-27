package com.magicbaits.web.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RelativeUrlTest {

	@Test
	void climbsOneLevelPerDirectory() {
		assertEquals("index.html", RelativeUrl.to("/purchase", "index.html"));
		assertEquals("../index.html", RelativeUrl.to("/session/login", "index.html"));
		assertEquals("../sign-in.html", RelativeUrl.to("/admin/panel.html", "sign-in.html"));
	}
}
