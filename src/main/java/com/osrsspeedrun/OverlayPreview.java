package com.osrsspeedrun;

import java.awt.AlphaComposite;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.annotation.Nullable;
import javax.swing.JComponent;

/**
 * The timer as it is drawn over the game, to see a look while choosing it.
 */
class OverlayPreview extends JComponent
{
	/** Room for the glow and the bump around a finished run. */
	private static final int GLOW = 8;
	/** Hardly there, for a timer that is not shown over the game. */
	static final AlphaComposite HIDDEN = AlphaComposite.SrcOver.derive(0.2f);

	private SplitsView shown = SplitsView.EMPTY;
	@Nullable
	private Finish finish;
	private FinishEffect effect = FinishEffect.NONE;

	void show(SplitsView view)
	{
		show(view, null, FinishEffect.NONE);
	}

	/**
	 * @param finish the end of the run to show with it, or null
	 * @param effect how to celebrate it
	 */
	void show(SplitsView view, @Nullable Finish finish, FinishEffect effect)
	{
		this.finish = finish;
		this.effect = effect;
		Dimension before = getPreferredSize();
		shown = view;
		if (!before.equals(getPreferredSize()))
		{
			revalidate();
		}
		repaint();
	}

	@Override
	public Dimension getPreferredSize()
	{
		int height = SplitsPainter.height(shown, shown.getLook().getSections());
		return new Dimension(0, finish == null ? height : height + FinishPainter.BANNER_HEIGHT + 2 * GLOW);
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D copy = (Graphics2D) graphics.create();
		if (shown.getLook().isHidden())
		{
			copy.setComposite(HIDDEN);
		}
		if (finish == null)
		{
			SplitsPainter.paint(copy, shown, getWidth(), shown.getLook().getSections());
		}
		else
		{
			int width = getWidth() - 2 * GLOW;
			int height = SplitsPainter.height(shown, shown.getLook().getSections());
			copy.translate(GLOW, GLOW);
			FinishPainter.bump(copy, finish, effect, width, height + FinishPainter.BANNER_HEIGHT);
			SplitsPainter.paint(copy, shown, width, shown.getLook().getSections());
			FinishPainter.paintBanner(copy, finish, height, width, effect != FinishEffect.NONE);
			FinishPainter.paintEffects(copy, finish, effect, width, height + FinishPainter.BANNER_HEIGHT);
		}
		copy.dispose();
	}
}
