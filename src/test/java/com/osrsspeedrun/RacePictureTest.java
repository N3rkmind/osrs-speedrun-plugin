package com.osrsspeedrun;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RacePictureTest
{
	@Test
	public void saysWhoIsRaced()
	{
		assertEquals("You vs your record", getCaption(RouteOptions.DEFAULT));
		assertEquals("You vs your last 12 runs", getCaption(RouteOptions.DEFAULT.withComparison(ComparisonSource.AVERAGE).withRuns(12)));
		assertEquals("You vs the run before", getCaption(RouteOptions.DEFAULT.withComparison(ComparisonSource.LAST_RUN)));
	}

	private static String getCaption(RouteOptions options)
	{
		RacePicture picture = new RacePicture();
		picture.show(options, 0);
		return picture.getCaption();
	}
}
