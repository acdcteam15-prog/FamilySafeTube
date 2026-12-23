package com.example.familysafetube

import kotlin.random.Random

/** One thing in the Connect quiz. [key] is also the picture name that replaces the emoji ("cow.png"). */
data class Thing(val key: String, val emoji: String, val ar: String, val en: String, val baby: Boolean = false)

/** Two things that belong together, and the sentence said when the child joins them. */
data class Link(val left: Thing, val right: Thing, val sentenceAr: String, val sentenceEn: String)

/**
 * The built-in pairs of the Connect quiz. Everything is an emoji, so it works with no downloads; a picture in
 * the parent's Drive folders with the same name as a [Thing.key] is shown instead (not for shadows).
 * Pure Kotlin, unit-tested.
 */
object ConnectContent {
    private val cow = Thing("cow", "🐮", "بَقَرَة", "Cow")
    private val monkey = Thing("monkey", "🐵", "قِرْد", "Monkey")
    private val mouse = Thing("mouse", "🐭", "فَأْر", "Mouse")
    private val cat = Thing("cat", "🐱", "قِطَّة", "Cat")
    private val dog = Thing("dog", "🐶", "كَلْب", "Dog")
    private val hen = Thing("hen", "🐔", "دَجاجَة", "Hen")
    private val rabbit = Thing("rabbit", "🐰", "أَرْنَب", "Rabbit")
    private val bee = Thing("bee", "🐝", "نَحْلَة", "Bee")
    private val panda = Thing("panda", "🐼", "باندا", "Panda")
    private val squirrel = Thing("squirrel", "🐿️", "سِنْجاب", "Squirrel")
    private val sheep = Thing("sheep", "🐑", "خَروف", "Sheep")
    private val duck = Thing("duck", "🦆", "بَطَّة", "Duck")
    private val horse = Thing("horse", "🐴", "حِصان", "Horse")
    private val elephant = Thing("elephant", "🐘", "فيل", "Elephant")
    private val fish = Thing("fish", "🐟", "سَمَكَة", "Fish")
    private val bird = Thing("bird", "🐦", "عُصْفور", "Bird")
    private val camel = Thing("camel", "🐫", "جَمَل", "Camel")
    private val spider = Thing("spider", "🕷️", "عَنْكَبوت", "Spider")
    private val penguin = Thing("penguin", "🐧", "بِطْريق", "Penguin")

    private val food = listOf(
        Link(Thing("grass", "🌿", "عُشْب", "Grass"), cow, "البَقَرَةُ تَأْكُلُ العُشْب", "The cow eats grass"),
        Link(Thing("banana", "🍌", "مَوْز", "Banana"), monkey, "القِرْدُ يَأْكُلُ المَوْز", "The monkey eats bananas"),
        Link(Thing("cheese", "🧀", "جُبْن", "Cheese"), mouse, "الفَأْرُ يَأْكُلُ الجُبْن", "The mouse eats cheese"),
        Link(fish, cat, "القِطَّةُ تَأْكُلُ السَّمَك", "The cat eats fish"),
        Link(Thing("bone", "🦴", "عَظْمَة", "Bone"), dog, "الكَلْبُ يَأْكُلُ العَظْم", "The dog chews a bone"),
        Link(Thing("corn", "🌽", "ذُرَة", "Corn"), hen, "الدَّجاجَةُ تَأْكُلُ الذُّرَة", "The hen eats corn"),
        Link(Thing("carrot", "🥕", "جَزَر", "Carrot"), rabbit, "الأَرْنَبُ يَأْكُلُ الجَزَر", "The rabbit eats carrots"),
        Link(Thing("flower", "🌸", "زَهْرَة", "Flower"), bee, "النَّحْلَةُ تُحِبُّ الأَزْهار", "The bee loves flowers"),
        Link(Thing("bamboo", "🎋", "خَيْزُران", "Bamboo"), panda, "الباندا يَأْكُلُ الخَيْزُران", "The panda eats bamboo"),
        Link(Thing("nut", "🌰", "بُنْدُق", "Nut"), squirrel, "السِّنْجابُ يَأْكُلُ البُنْدُق", "The squirrel eats nuts")
    )

    private val source = listOf(
        Link(Thing("milk", "🥛", "حَليب", "Milk"), cow, "الحَليبُ مِنَ البَقَرَة", "Milk comes from the cow"),
        Link(Thing("egg", "🥚", "بَيْضَة", "Egg"), hen, "البَيْضُ مِنَ الدَّجاجَة", "Eggs come from the hen"),
        Link(Thing("honey", "🍯", "عَسَل", "Honey"), bee, "العَسَلُ مِنَ النَّحْل", "Honey comes from bees"),
        Link(Thing("apple", "🍎", "تُفّاحَة", "Apple"), Thing("tree", "🌳", "شَجَرَة", "Tree"), "التُّفّاحُ مِنَ الشَّجَرَة", "Apples grow on a tree"),
        Link(Thing("wool", "🧶", "صوف", "Wool"), sheep, "الصّوفُ مِنَ الخَروف", "Wool comes from the sheep"),
        Link(Thing("coconut", "🥥", "جَوْزُ الهِنْد", "Coconut"), Thing("palm", "🌴", "نَخْلَة", "Palm tree"), "جَوْزُ الهِنْدِ مِنَ النَّخْلَة", "Coconuts grow on a palm tree"),
        Link(Thing("bread", "🍞", "خُبْز", "Bread"), Thing("wheat", "🌾", "قَمْح", "Wheat"), "الخُبْزُ مِنَ القَمْح", "Bread is made from wheat")
    )

    private val babies = listOf(
        Link(cow, Thing("calf", "🐮", "عِجْل", "Calf", true), "صَغيرُ البَقَرَةِ هُوَ العِجْل", "A baby cow is a calf"),
        Link(hen, Thing("chick", "🐤", "صوص", "Chick", true), "صَغيرُ الدَّجاجَةِ هُوَ الصّوص", "A baby hen is a chick"),
        Link(sheep, Thing("lamb", "🐑", "حَمَل", "Lamb", true), "صَغيرُ الخَروفِ هُوَ الحَمَل", "A baby sheep is a lamb"),
        Link(duck, Thing("duckling", "🦆", "فَرْخُ البَطّ", "Duckling", true), "صَغيرُ البَطَّةِ هُوَ فَرْخُ البَطّ", "A baby duck is a duckling"),
        Link(cat, Thing("kitten", "🐱", "هُرَيْرَة", "Kitten", true), "صَغيرُ القِطَّةِ هُوَ الهُرَيْرَة", "A baby cat is a kitten"),
        Link(dog, Thing("puppy", "🐶", "جَرْو", "Puppy", true), "صَغيرُ الكَلْبِ هُوَ الجَرْو", "A baby dog is a puppy"),
        Link(horse, Thing("foal", "🐴", "مُهْر", "Foal", true), "صَغيرُ الحِصانِ هُوَ المُهْر", "A baby horse is a foal"),
        Link(elephant, Thing("elephant calf", "🐘", "دَغْفَل", "Elephant calf", true), "صَغيرُ الفيلِ هُوَ الدَّغْفَل", "A baby elephant is a calf")
    )

    private val homes = listOf(
        Link(fish, Thing("water", "🌊", "ماء", "Water"), "السَّمَكَةُ تَعيشُ في الماء", "The fish lives in water"),
        Link(bird, Thing("tree", "🌳", "شَجَرَة", "Tree"), "العُصْفورُ يَعيشُ عَلى الشَّجَرَة", "The bird lives in a tree"),
        Link(dog, Thing("house", "🏠", "بَيْت", "House"), "الكَلْبُ يَعيشُ في البَيْت", "The dog lives in a house"),
        Link(camel, Thing("desert", "🏜️", "صَحْراء", "Desert"), "الجَمَلُ يَعيشُ في الصَّحْراء", "The camel lives in the desert"),
        Link(spider, Thing("web", "🕸️", "شَبَكَة", "Web"), "العَنْكَبوتُ يَعيشُ في الشَّبَكَة", "The spider lives in a web"),
        Link(penguin, Thing("ice", "🧊", "جَليد", "Ice"), "البِطْريقُ يَعيشُ عَلى الجَليد", "The penguin lives on the ice")
    )

    private val shadows = listOf(cow, monkey, cat, dog, rabbit, duck, horse, elephant, fish, camel, penguin,
        Thing("car", "🚗", "سَيّارَة", "Car"), Thing("airplane", "✈️", "طائِرَة", "Airplane"), Thing("butterfly", "🦋", "فَراشَة", "Butterfly"),
        Thing("turtle", "🐢", "سُلَحْفاة", "Turtle"), Thing("apple", "🍎", "تُفّاحَة", "Apple"))
        .map { Link(it, it, it.ar, it.en) }

    fun links(kind: MatchKind): List<Link> = when (kind) {
        MatchKind.ANIMAL_FOOD -> food
        MatchKind.FOOD_SOURCE -> source
        MatchKind.MOTHER_BABY -> babies
        MatchKind.ANIMAL_HOME -> homes
        MatchKind.SHADOW -> shadows
        else -> emptyList()
    }

    fun size(kind: MatchKind): Int = links(kind).size

    private fun prefix(kind: MatchKind) = "p_${kind.name.lowercase()}_"

    private fun linkKey(link: Link) = link.left.key + "+" + link.right.key

    /** The sentence for a matched pair (null for a pair that is not from this quiz). */
    fun sentence(kind: MatchKind, pairId: String, lang: QuizLang): String? =
        links(kind).firstOrNull { prefix(kind) + linkKey(it) == pairId }?.let { if (lang == QuizLang.AR) it.sentenceAr else it.sentenceEn }

    /**
     * The card for one thing. A picture of the parent's with the same name replaces the emoji (and brings
     * any voice or sound recorded for it); otherwise the catalog may supply a bundled animal sound.
     */
    fun card(thing: Thing, pictures: List<QuizCard>, shadow: Boolean = false): QuizCard {
        val photo = if (shadow) null else
            pictures.firstOrNull { it.enabled && it.art is CardArt.Picture && it.labelEn.equals(thing.key, ignoreCase = true) }
        val id = (if (shadow) "shadow_" else "connect_") + thing.key.replace(' ', '-')
        return QuizCard(
            id = id, picturePath = photo?.picturePath.orEmpty(), labelEn = thing.en, nameAr = thing.ar, nameEn = thing.en,
            enabled = true, needsArabicName = false,
            builtInSoundKey = if (photo != null) photo.builtInSoundKey else QuizCatalog.lookup(thing.en)?.soundKey,
            soundFile = photo?.soundFile, voiceArFile = photo?.voiceArFile, voiceEnFile = photo?.voiceEnFile,
            art = photo?.art ?: CardArt.Emoji(thing.emoji, thing.baby, shadow)
        )
    }

    /** [count] random pairs for one board. No picture appears twice on the same side. */
    fun pairs(kind: MatchKind, pictures: List<QuizCard>, count: Int, random: Random): List<MatchPair> =
        links(kind).shuffled(random).take(count).map {
            MatchPair(prefix(kind) + linkKey(it), card(it.left, pictures), card(it.right, pictures, shadow = kind == MatchKind.SHADOW))
        }

    /** Every card the quiz can show, for the sticker album. */
    fun allCards(pictures: List<QuizCard>): List<QuizCard> =
        MatchKind.CONNECT.filter { it != MatchKind.SHADOW }.flatMap { links(it) }.flatMap { listOf(it.left, it.right) }
            .distinctBy { it.key }.map { card(it, pictures) }
}
