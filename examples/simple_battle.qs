character("Warrior", 100);
character("Mage", 80);
player("Warrior");

attack("Warrior", "Mage", 15, 1.5);
log_battle("The Warrior attacks the Mage!", 1);
heal("Mage", 20);
log_battle("The Mage heals.", 1);
