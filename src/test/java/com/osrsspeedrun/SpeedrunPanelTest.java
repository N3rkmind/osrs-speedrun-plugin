package com.osrsspeedrun;

import java.lang.reflect.Proxy;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class SpeedrunPanelTest
{
	@Test
	public void opensBeforeAnyRouteIsLoaded() throws Exception
	{
		// Only the view is asked for something. The rest does nothing.
		SpeedrunPanel.Controller controller = (SpeedrunPanel.Controller) Proxy.newProxyInstance(getClass().getClassLoader(),
			new Class<?>[]{SpeedrunPanel.Controller.class}, (proxy, method, arguments) ->
			{
				if (method.getName().equals("getView"))
				{
					return SplitsView.EMPTY;
				}
				return method.getReturnType() == boolean.class ? false : null;
			});
		SwingUtilities.invokeAndWait(() -> new SpeedrunPanel(controller));
	}
}
