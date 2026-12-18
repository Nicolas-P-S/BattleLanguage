character("Warrior", 100);
character("Harllem", 150);

player("Warrior");

int turn = 1;

while (health("Harllem") > 0 && health("Warrior") > 0) {

    attack("Warrior", "Harllem", 20, 1.0);

    log_battle("O guerreiro atacou Harllem!", turn);

    if (health("Harllem") > 0) {
        attack("Harllem", "Warrior", 15, 2.0);
        log_battle("Harllem realizou um ataque especial!", turn);
    }

    if (health("Warrior") < 40) {
        heal("Warrior", 30);
    }

    turn = turn + 1;
}
