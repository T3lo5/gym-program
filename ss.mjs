import fs from 'node:fs';
const p='Z:/home/andersonfranciscato/HD/github-personal/test-personal/app/src/main/java/com/treinos/app/ui/screens/SettingsScreen.kt';
const c=fs.readFileSync(p,'utf8');
const lines=c.split('\n');
lines.forEach((l,i)=>{ if(/Expanded|expanded|SectionTitle|TreinosCard/.test(l)) console.log((i+1)+': '+l.trim().slice(0,120)); });