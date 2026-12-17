personagem("Guerreiro", 100);
personagem("Dragão", 150);
int turno = 1;

while (vida("Dragão") > 0) {
    atacar("Guerreiro", "Dragão", 15 + turno * 2, 1.5);
    log_batalha("Guerreiro ataca!", turno);
    if (vida("Guerreiro") < 40) {
        curar("Guerreiro", 30);
    }
    turno = turno + 1;
}
