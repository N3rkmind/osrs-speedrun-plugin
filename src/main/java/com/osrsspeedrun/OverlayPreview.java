package com.osrsspeedrun;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JComponent;

/**
 * The timer as it is drawn over the game, to see a look while choosing it.
 */
class OverlayPreview extends JComponent
{
	private SplitsView shown = SplitsView.EMPTY;

	void show(SplitsView view)
	{
		boolean resized = shown.getRows().size() != view.getRows().size() || !shown.getLook().equals(view.getLook());
		shown = view;
		if (resized)
		{
			revalidate();
		}
		repaint();
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(0, SplitsPainter.height(shown, shown.getLook().getSections()));
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D copy = (Graphics2D) graphics.create();
		SplitsPainter.paint(copy, shown, getWidth(), shown.getLook().getSections());
		copy.dispose();
	}
}
