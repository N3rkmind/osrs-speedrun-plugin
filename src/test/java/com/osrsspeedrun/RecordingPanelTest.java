package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import org.junit.Test;

public class RecordingPanelTest
{
	@Test
	public void saysWhatIsMissingUntilTheRouteCanBeSaved()
	{
		assertNotEquals("", RecordingPanel.describeMissing(0, "My run"));
		assertNotEquals("", RecordingPanel.describeMissing(1, "My run"));
		assertNotEquals("", RecordingPanel.describeMissing(2, ""));
		assertEquals("", RecordingPanel.describeMissing(2, "My run"));
	}
}
