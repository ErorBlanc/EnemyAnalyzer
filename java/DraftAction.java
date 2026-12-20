import java.util.Map;

abstract class DraftAction {
    final String hero;
    DraftAction(String hero) {
        this.hero = hero;
    }

    abstract void count(Map<String, Integer> picks, Map<String, Integer> bans);
}

class Pick extends DraftAction {
    Pick(String hero) {
        super(hero);
    }

    @Override
    void count(Map<String, Integer> picks, Map<String, Integer> bans) {
        picks.merge(hero, 1, Integer::sum);
    }
}

class Ban extends DraftAction {
    Ban(String hero) {
        super(hero);
    }

    @Override
    void count(Map<String, Integer> picks, Map<String, Integer> bans) {
        bans.merge(hero, 1, Integer::sum);
    }
}

