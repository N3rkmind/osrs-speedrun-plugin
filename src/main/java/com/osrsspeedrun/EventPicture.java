package com.osrsspeedrun;

import java.util.Locale;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.hiscore.HiscoreSkill;

/**
 * Which of the game's own icons stands for an event: that of a skill, an item or a boss. The others are null.
 */
@Value
class EventPicture
{
	@Nullable
	Skill skill;
	@Nullable
	Integer item;
	@Nullable
	HiscoreSkill boss;

	/**
	 * @return the icon, or null if none fits
	 */
	@Nullable
	static EventPicture find(RecordedEvent line)
	{
		GameEvent event = line.getEvent();
		if (event.isAttack())
		{
			// The game has no icons of ordinary monsters.
			return ofSkill(event.isSpell() ? Skill.MAGIC : Skill.ATTACK);
		}
		if (line.getItem() != null)
		{
			return ofItem(line.getItem());
		}
		if (line.getSkill() != null)
		{
			return ofSkill(line.getSkill());
		}
		switch (event.getCategory())
		{
			case LAP:
				return ofSkill(Skill.AGILITY);
			case COLLECTION_LOG:
				return ofItem(ItemID.COLLECTION_LOG);
			case INTERACTION:
				return findUse(event.getName().toLowerCase(Locale.ROOT));
			default:
				HiscoreSkill boss = RoutePictures.find(event.getName());
				return boss == null ? ofItem(ItemID.SKULL) : new EventPicture(null, null, boss);
		}
	}

	@Nullable
	private static EventPicture findUse(String name)
	{
		if (Stream.of("chest", "coffin", "sarcophagus").anyMatch(name::contains))
		{
			return ofItem(ItemID.CASKET);
		}
		if (Stream.of("open ", "enter ", "exit ", "pass", "quick-", "leave ").anyMatch(name::startsWith))
		{
			return ofItem(ItemID.CRYSTAL_KEY);
		}
		return null;
	}

	private static EventPicture ofSkill(Skill skill)
	{
		return new EventPicture(skill, null, null);
	}

	private static EventPicture ofItem(int item)
	{
		return new EventPicture(null, item, null);
	}
}
