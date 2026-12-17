character("Warrior", 100);
character("Dragon", 150);
player("Warrior");
int turn = 1;

while (health("Dragon") > 0) {
    attack("Warrior", "Dragon", 15 + turn * 2, 1.5);
    log_battle("The Warrior attacks!", turn);
    if (health("Warrior") < 40) {
        heal("Warrior", 30);
    }
    turn = turn + 1;
}
