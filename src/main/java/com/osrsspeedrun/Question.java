package com.osrsspeedrun;

import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * One of the main settings of the plugin, as a question. {@link SetupPage} asks them one by one, and {@link SettingsPage}
 * lists them.
 */
@Value
class Question
{
	String text;
	/** What it is about, in as few words as fit next to the answer. */
	String title;
	List<Answer> answers;
	/** The end of a run that this is about, or null if it is about something else. */
	@Nullable
	Outcome outcome;
	/** Whether to show a {@link RacePicture} with it instead of the timer. */
	boolean race;

	@Value
	@AllArgsConstructor
	static class Answer
	{
		String name;
		String description;
		/** Whether this is the setting now. */
		Predicate<SplitsView> chosen;
		Runnable choose;
		/** Whether there are {@link LookParts} to choose from once this is chosen. */
		boolean parts;

		private Answer(String name, String description, Predicate<SplitsView> chosen, Runnable choose)
		{
			this(name, description, chosen, choose, false);
		}
	}

	/** The name of the answer that is the setting now. */
	String getAnswer(SplitsView view)
	{
		return answers.stream().filter(answer -> answer.getChosen().test(view)).findFirst().map(Answer::getName).orElse("-");
	}

	static List<Question> createAll(SpeedrunPanel.Controller controller)
	{
		return List.of(
			new Question("What should the timer show?", "Timer shows", List.of(
				new Answer("Recommended", "What suits each speedrun", view -> controller.hasOwnLooks(), () ->
				{
					// For those that have no look of their own.
					controller.setLook(Look.CLASSIC);
					controller.setOwnLooks(true);
				}),
				new Answer("Override", "The same parts for every speedrun", view -> !controller.hasOwnLooks(), () -> controller.setOwnLooks(false), true)), null, false),
			new Question("Who do you race against?", "Race against", List.of(
				comparison(controller, ComparisonSource.PERSONAL_BEST, "Your best run", "Always chase your record"),
				comparison(controller, ComparisonSource.AVERAGE, "Your average", "Of your last runs"),
				comparison(controller, ComparisonSource.LAST_RUN, "Your last run", "A bit better each time")), null, true),
			new Question("What should a split show?", "Splits show", List.of(
				new Answer("Time since the start", "Your total at that moment", view -> view.getPluginOptions().getSplitTimes() == SplitTimes.TOTAL,
					() -> controller.setDefaults(RouteOptions.DEFAULT.withSplitTimes(SplitTimes.TOTAL))),
				new Answer("That split alone", "How long that part took", view -> view.getPluginOptions().getSplitTimes() == SplitTimes.SEGMENT,
					() -> controller.setDefaults(RouteOptions.DEFAULT.withSplitTimes(SplitTimes.SEGMENT)))), null, false),
			effects(controller, Outcome.SLOWER, "Slower than your average?", "Slower run", "A small bump, and a white sweep"),
			effects(controller, Outcome.FASTER, "Better than your average?", "Better run", "A small bump, and a slow blue sweep"),
			effects(controller, Outcome.BEST, "A new personal best?", "New best", "Gold light that rises, three times"));
	}

	private static Question effects(SpeedrunPanel.Controller controller, Outcome outcome, String text, String title, String light)
	{
		return new Question(text, title, List.of(
			effect(controller, outcome, FinishEffect.LIGHT, "Light", light),
			effect(controller, outcome, FinishEffect.SPEED_LINES, "Speed lines", "Light, and lines that shoot up"),
			effect(controller, outcome, FinishEffect.NONE, "Just my time", "No animation")), outcome, false);
	}

	private static Answer effect(SpeedrunPanel.Controller controller, Outcome outcome, FinishEffect effect, String name, String description)
	{
		return new Answer(name, description, view -> controller.getFinishEffect(outcome) == effect,
			() -> controller.setFinishEffect(outcome, effect));
	}

	private static Answer comparison(SpeedrunPanel.Controller controller, ComparisonSource source, String name, String description)
	{
		return new Answer(name, description, view -> view.getPluginOptions().getComparison() == source,
			() -> controller.setDefaults(RouteOptions.DEFAULT.withComparison(source)));
	}
}
