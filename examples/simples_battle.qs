personagem("Guerreiro", 100);
personagem("Mago", 80);

atacar("Guerreiro", "Mago", 15, 1.5);
log_batalha("Guerreiro ataca o Mago!", 1);
curar("Mago", 20);
log_batalha("Mago se cura.", 1);
