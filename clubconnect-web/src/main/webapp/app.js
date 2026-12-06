/* ClubConnect FSS : interface web (PWA) qui consomme l'API REST /api. */
'use strict';

const API = 'api';
const etat = {
  jeton: localStorage.getItem('cc.jeton'),
  moi: JSON.parse(localStorage.getItem('cc.moi') || 'null'),
  clubs: [], salles: [], evenements: [],
  dernierNotif: -1, notifs: [], timerNotifs: null, timerQr: null, camera: null,
};

/* ---------- Outils ---------- */
const $ = s => document.querySelector(s);
const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmtDate = iso => new Date(iso).toLocaleString('fr-FR', { weekday: 'short', day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' });
const fmtHeure = iso => new Date(iso).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
const pourInput = iso => iso ? iso.slice(0, 16) : '';
const estOfficer = () => etat.moi?.role === 'OFFICER';

function toast(message, type = '') {
  const t = document.createElement('div');
  t.className = 'toast ' + type;
  t.textContent = message;
  $('#toasts').appendChild(t);
  setTimeout(() => t.remove(), 4500);
}

/** Appel REST : ajoute le jeton, lit le JSON, transforme une erreur en exception lisible. */
async function api(chemin, options = {}) {
  const entetes = { 'Accept': 'application/json' };
  if (options.corps !== undefined) entetes['Content-Type'] = 'application/json';
  if (etat.jeton) entetes['Authorization'] = 'Bearer ' + etat.jeton;
  const rep = await fetch(API + chemin, {
    method: options.methode || 'GET', headers: entetes,
    body: options.corps !== undefined ? JSON.stringify(options.corps) : undefined,
  });
  const texte = await rep.text();
  const donnees = texte ? JSON.parse(texte) : null;
  if (rep.status === 401 && etat.jeton && chemin !== '/auth/login') {
    deconnecter();
    toast('Session expirée : reconnectez-vous', 'ko');
  }
  if (!rep.ok && !options.accepterErreur) {
    const e = new Error(donnees?.message || ('Erreur HTTP ' + rep.status));
    e.code = donnees?.code; e.statut = rep.status;
    throw e;
  }
  return options.accepterErreur ? { statut: rep.status, donnees } : donnees;
}

/* ---------- Fenêtre modale (formulaires) ---------- */
function formulaire(titre, champs, valider) {
  $('#titreModale').textContent = titre;
  $('#erreurModale').hidden = true;
  $('#champsModale').innerHTML = champs.map(c => {
    const attrs = `id="champ-${c.nom}" name="${c.nom}" ${c.requis ? 'required' : ''} ${c.min !== undefined ? `min="${c.min}"` : ''} ${c.max !== undefined ? `max="${c.max}"` : ''}`;
    let saisie;
    if (c.type === 'select') {
      saisie = `<select ${attrs}>${c.options.map(o => `<option value="${esc(o.valeur)}" ${String(o.valeur) === String(c.valeur ?? '') ? 'selected' : ''}>${esc(o.libelle)}</option>`).join('')}</select>`;
    } else if (c.type === 'textarea') {
      saisie = `<textarea ${attrs} rows="3">${esc(c.valeur)}</textarea>`;
    } else {
      saisie = `<input type="${c.type || 'text'}" ${attrs} value="${esc(c.valeur)}" ${c.auto ? `autocomplete="${c.auto}"` : ''}>`;
    }
    return `<label>${esc(c.libelle)}${saisie}</label>`;
  }).join('');
  const dlg = $('#modale');
  $('#formModale').onsubmit = async ev => {
    ev.preventDefault();
    const valeurs = Object.fromEntries(champs.map(c => [c.nom, $('#champ-' + c.nom).value]));
    try {
      $('#btnValiderModale').disabled = true;
      await valider(valeurs);
      dlg.close();
    } catch (e) {
      $('#erreurModale').textContent = e.message + (e.code ? ` (${e.code})` : '');
      $('#erreurModale').hidden = false;
    } finally {
      $('#btnValiderModale').disabled = false;
    }
  };
  dlg.showModal();
  dlg.querySelector('input,select,textarea')?.focus();
}
$('#btnAnnulerModale').onclick = () => $('#modale').close();

/* ---------- Connexion ---------- */
function majSession() {
  document.body.classList.toggle('connecte', !!etat.jeton);
  document.body.classList.toggle('officer', estOfficer());
  document.body.classList.toggle('etudiant', etat.moi?.role === 'ETUDIANT');
  $('#quiSuisJe').textContent = etat.moi ? `${etat.moi.nom} · ${etat.moi.role === 'OFFICER' ? 'Officer' : 'Étudiant'}` : '';
  clearInterval(etat.timerNotifs);
  if (etat.jeton) {
    etat.dernierNotif = -1;
    lireNotifications();
    etat.timerNotifs = setInterval(lireNotifications, 3000);
  }
}

$('#btnConnexion').onclick = () => formulaire('Connexion', [
  { nom: 'nom', libelle: 'Nom d\'utilisateur', requis: true, auto: 'username' },
  { nom: 'motDePasse', libelle: 'Mot de passe', type: 'password', requis: true, auto: 'current-password' },
], async v => {
  const r = await api('/auth/login', { methode: 'POST', corps: v });
  etat.jeton = r.jeton; etat.moi = r.utilisateur;
  localStorage.setItem('cc.jeton', r.jeton);
  localStorage.setItem('cc.moi', JSON.stringify(r.utilisateur));
  majSession();
  toast('Bienvenue ' + r.utilisateur.nom, 'ok');
  naviguer();
});

function deconnecter() {
  etat.jeton = null; etat.moi = null;
  localStorage.removeItem('cc.jeton'); localStorage.removeItem('cc.moi');
  majSession();
  if (['#qr', '#scanner'].includes(location.hash)) location.hash = '#evenements';
}
$('#btnDeconnexion').onclick = () => { deconnecter(); toast('Déconnecté'); };

/* ---------- Notifications (abonné JMS côté serveur -> table -> polling 3 s) ---------- */
async function lireNotifications() {
  try {
    const r = await api('/me/notifications?apres=' + etat.dernierNotif);
    const premiere = etat.dernierNotif < 0;
    etat.dernierNotif = r.dernierId;
    if (premiere) return;
    for (const n of r.notifications) {
      etat.notifs.unshift(n);
      toast(n.message, n.type === 'ANNULATION' ? 'ko' : 'info');
      if (n.type === 'NOUVEL_EVENEMENT' && location.hash.startsWith('#evenements')) chargerEvenements();
      if ((n.type === 'POINTS' || n.type === 'BADGE') && location.hash === '#qr') chargerProfil();
    }
    if (r.notifications.length) afficherNotifs(r.notifications.length);
  } catch (e) { /* serveur momentanément injoignable : on réessaie au prochain tour */ }
}
function afficherNotifs(nouvelles = 0) {
  const b = $('#nbNotifs');
  if (nouvelles) { b.textContent = Number(b.textContent || 0) + nouvelles; b.hidden = false; }
  $('#listeNotifs').innerHTML = etat.notifs.length
    ? etat.notifs.slice(0, 30).map(n => `<li>${esc(n.message)}<small>${esc(n.type)} · ${fmtHeure(n.creeLe)}</small></li>`).join('')
    : '<li class="vide">Aucune notification pour l\'instant.</li>';
}
$('#cloche').onclick = () => {
  const p = $('#panneauNotifs');
  p.hidden = !p.hidden;
  $('#nbNotifs').hidden = true; $('#nbNotifs').textContent = '0';
  afficherNotifs();
};

/* ---------- Données de référence ---------- */
async function chargerReferences() {
  [etat.clubs, etat.salles] = await Promise.all([api('/clubs'), api('/salles')]);
  const f = $('#filtreClub'), choix = f.value;
  f.innerHTML = '<option value="">Tous</option>' + etat.clubs.map(c => `<option value="${c.id}">${esc(c.nom)}</option>`).join('');
  f.value = choix;
}

/* ---------- Événements ---------- */
async function chargerEvenements() {
  const p = new URLSearchParams();
  if ($('#filtreClub').value) p.set('clubId', $('#filtreClub').value);
  if ($('#filtreDate').value) p.set('date', $('#filtreDate').value);
  etat.evenements = await api('/evenements' + (p.toString() ? '?' + p : ''));
  const maintenant = new Date();
  $('#listeEvenements').innerHTML = etat.evenements.length ? etat.evenements.map(e => {
    const enCours = new Date(e.debut) <= maintenant && maintenant <= new Date(e.fin);
    return `<article class="carte">
      <span class="etiquette ${enCours ? 'encours' : ''}">${enCours ? 'En cours' : esc(e.club.nom)}</span>
      <h2>${esc(e.titre)}</h2>
      <p class="meta">📅 ${fmtDate(e.debut)} → ${fmtHeure(e.fin)}</p>
      <p class="meta">📍 ${esc(e.salle.nom)} · ${e.capacite} places · ${esc(e.club.nom)}</p>
      ${e.description ? `<p>${esc(e.description)}</p>` : ''}
      <div class="actions-carte si-officer">
        <button class="btn petit secondaire" data-modifier-evt="${e.id}">Modifier</button>
        <button class="btn petit danger" data-supprimer-evt="${e.id}">Annuler</button>
      </div></article>`;
  }).join('') : '<p class="vide">Aucun événement pour ces critères.</p>';
}
$('#filtreClub').onchange = chargerEvenements;
$('#filtreDate').onchange = chargerEvenements;
$('#btnEffacerFiltres').onclick = () => { $('#filtreClub').value = ''; $('#filtreDate').value = ''; chargerEvenements(); };

function formEvenement(e) {
  formulaire(e ? 'Modifier l\'événement' : 'Nouvel événement', [
    { nom: 'titre', libelle: 'Titre', requis: true, valeur: e?.titre },
    { nom: 'clubId', libelle: 'Club', type: 'select', valeur: e?.club.id, options: etat.clubs.map(c => ({ valeur: c.id, libelle: c.nom })) },
    { nom: 'salleId', libelle: 'Salle', type: 'select', valeur: e?.salle.id, options: etat.salles.map(s => ({ valeur: s.id, libelle: `${s.nom} (${s.capacite} places)` })) },
    { nom: 'debut', libelle: 'Début', type: 'datetime-local', requis: true, valeur: pourInput(e?.debut) },
    { nom: 'fin', libelle: 'Fin', type: 'datetime-local', requis: true, valeur: pourInput(e?.fin) },
    { nom: 'capacite', libelle: 'Capacité (vide = celle de la salle)', type: 'number', min: 1, valeur: e?.capacite },
    { nom: 'description', libelle: 'Description', type: 'textarea', valeur: e?.description },
  ], async v => {
    const corps = { ...v, clubId: +v.clubId, salleId: +v.salleId, capacite: v.capacite ? +v.capacite : null };
    if (e) await api('/evenements/' + e.id, { methode: 'PUT', corps });
    else await api('/evenements', { methode: 'POST', corps });
    toast(e ? 'Événement modifié' : 'Événement créé : salle réservée', 'ok');
    chargerEvenements();
  });
}
$('#btnNouvelEvt').onclick = () => formEvenement(null);
$('#listeEvenements').onclick = async ev => {
  const m = ev.target.dataset.modifierEvt, s = ev.target.dataset.supprimerEvt;
  if (m) formEvenement(etat.evenements.find(e => e.id === +m));
  if (s && confirm('Annuler cet événement ? Les présents seront notifiés.')) {
    try { await api('/evenements/' + s, { methode: 'DELETE' }); toast('Événement annulé', 'ok'); chargerEvenements(); }
    catch (e) { toast(e.message, 'ko'); }
  }
};

/* ---------- Clubs ---------- */
async function chargerClubs() {
  await chargerReferences();
  $('#listeClubs').innerHTML = etat.clubs.length ? etat.clubs.map(c => `<article class="carte">
    <h2>${esc(c.nom)}</h2><p class="meta">${esc(c.description || 'Pas de description')}</p>
    <div class="actions-carte">
      <a class="btn petit secondaire" href="#evenements" data-voir-club="${c.id}">Ses événements</a>
      <button class="btn petit secondaire si-officer" data-modifier-club="${c.id}">Modifier</button>
      <button class="btn petit danger si-officer" data-supprimer-club="${c.id}">Supprimer</button>
    </div></article>`).join('') : '<p class="vide">Aucun club.</p>';
}
function formClub(c) {
  formulaire(c ? 'Modifier le club' : 'Nouveau club', [
    { nom: 'nom', libelle: 'Nom', requis: true, valeur: c?.nom },
    { nom: 'description', libelle: 'Description', type: 'textarea', valeur: c?.description },
  ], async v => {
    if (c) await api('/clubs/' + c.id, { methode: 'PUT', corps: v });
    else await api('/clubs', { methode: 'POST', corps: v });
    toast('Club enregistré', 'ok'); chargerClubs();
  });
}
$('#btnNouveauClub').onclick = () => formClub(null);
$('#listeClubs').onclick = async ev => {
  const d = ev.target.dataset;
  if (d.voirClub) { $('#filtreClub').value = d.voirClub; }
  if (d.modifierClub) formClub(etat.clubs.find(c => c.id === +d.modifierClub));
  if (d.supprimerClub && confirm('Supprimer ce club ?')) {
    try { await api('/clubs/' + d.supprimerClub, { methode: 'DELETE' }); toast('Club supprimé', 'ok'); chargerClubs(); }
    catch (e) { toast(e.message, 'ko'); }
  }
};

/* ---------- Salles ---------- */
const TYPES = [['AMPHI', 'Amphithéâtre'], ['SALLE_TD', 'Salle de TD'], ['LABO', 'Laboratoire'], ['SALLE_REUNION', 'Salle de réunion']];
async function chargerSalles() {
  await chargerReferences();
  $('#listeSalles').innerHTML = etat.salles.map(s => `<tr>
    <td>${esc(s.nom)}</td><td>${esc((TYPES.find(t => t[0] === s.type) || [, s.type])[1])}</td><td>${s.capacite}</td><td>${esc(s.equipements || '')}</td>
    <td class="si-officer"><button class="btn petit secondaire" data-modifier-salle="${s.id}">Modifier</button>
      <button class="btn petit danger" data-supprimer-salle="${s.id}">Supprimer</button></td></tr>`).join('');
}
function formSalle(s) {
  formulaire(s ? 'Modifier la salle' : 'Nouvelle salle', [
    { nom: 'nom', libelle: 'Nom', requis: true, valeur: s?.nom },
    { nom: 'type', libelle: 'Type', type: 'select', valeur: s?.type, options: TYPES.map(([v, l]) => ({ valeur: v, libelle: l })) },
    { nom: 'capacite', libelle: 'Capacité (1 à 1000)', type: 'number', min: 1, max: 1000, requis: true, valeur: s?.capacite },
    { nom: 'equipements', libelle: 'Équipements', valeur: s?.equipements },
  ], async v => {
    const corps = { ...v, capacite: +v.capacite };
    if (s) await api('/salles/' + s.id, { methode: 'PUT', corps });
    else await api('/salles', { methode: 'POST', corps });
    toast('Salle enregistrée', 'ok'); chargerSalles();
  });
}
$('#btnNouvelleSalle').onclick = () => formSalle(null);
$('#listeSalles').onclick = async ev => {
  const d = ev.target.dataset;
  if (d.modifierSalle) formSalle(etat.salles.find(s => s.id === +d.modifierSalle));
  if (d.supprimerSalle && confirm('Supprimer cette salle ?')) {
    try { await api('/salles/' + d.supprimerSalle, { methode: 'DELETE' }); toast('Salle supprimée', 'ok'); chargerSalles(); }
    catch (e) { toast(e.message, 'ko'); }
  }
};

/* ---------- Classement ---------- */
async function chargerClassement() {
  const c = await api('/classement');
  $('#listeClassement').innerHTML = c.top.map(l => `<tr class="${c.moi && c.moi.id === l.id ? 'moi' : ''}">
    <td>${l.rang}</td><td>${esc(l.nom)}</td><td>${l.points}</td><td>${l.presences}</td></tr>`).join('')
    || '<tr><td colspan="4" class="vide">Personne pour l\'instant.</td></tr>';
  $('#maPlace').hidden = !c.moi;
  if (c.moi) $('#maPlace').innerHTML = `Votre rang : <b>${c.moi.rang}</b> avec <b>${c.moi.points}</b> points.`;
}

/* ---------- Mon QR (étudiant) ---------- */
async function chargerProfil() {
  const p = await api('/me');
  $('#monNom').textContent = p.utilisateur.nom;
  $('#mesPoints').textContent = p.utilisateur.points;
  $('#mesPresences').textContent = p.utilisateur.nbPresences;
  $('#monRang').textContent = p.rang;
  $('#mesBadges').innerHTML = p.badges.length ? p.badges.map(b => `<span class="badge">🏅 ${esc(b)}</span>`).join('') : '<span class="vide">Pas encore de badge : venez à un événement !</span>';
}
async function rafraichirQr() {
  try {
    const q = await api('/me/qr');
    $('#imageQr').src = q.image;
    $('#texteQr').textContent = q.qr;
    let reste = q.secondesRestantes;
    const tic = () => {
      $('#secondesQr').textContent = reste;
      $('#barreQr').style.width = (reste / 30 * 100) + '%';
      if (reste-- <= 0) { rafraichirQr(); return; }
      etat.timerQr = setTimeout(tic, 1000);
    };
    clearTimeout(etat.timerQr);
    tic();
  } catch (e) { toast(e.message, 'ko'); }
}

/* ---------- Scanner (officer) ---------- */
async function preparerScanner() {
  const evts = await api('/evenements');
  const maintenant = Date.now();
  const pertinents = evts.filter(e => new Date(e.fin) >= maintenant);
  $('#scanEvenement').innerHTML = pertinents.map(e => {
    const ouvert = new Date(e.debut) - 30 * 60000 <= maintenant;
    return `<option value="${e.id}">${ouvert ? '● ' : ''}${esc(e.titre)} · ${fmtDate(e.debut)}</option>`;
  }).join('');
}
async function envoyerScan(qr) {
  const zone = $('#resultatScan');
  const r = await api('/presences', { methode: 'POST', corps: { evenementId: +$('#scanEvenement').value, qr: qr.trim() }, accepterErreur: true });
  const d = r.donnees || {};
  zone.hidden = false;
  if (r.statut === 201) {
    zone.className = 'resultat ok';
    zone.innerHTML = `✔ ${esc(d.etudiant)} : présence enregistrée, ${d.pointsTotal} points${d.nouveauBadge ? ` · nouveau badge « ${esc(d.nouveauBadge)} »` : ''}`;
  } else {
    zone.className = 'resultat ko';
    zone.innerHTML = `✘ ${esc(d.statut || d.code || r.statut)} : ${esc(d.message || '')}`;
  }
}
$('#btnScanManuel').onclick = () => { if ($('#qrManuel').value.trim()) envoyerScan($('#qrManuel').value).then(() => $('#qrManuel').value = ''); };
$('#btnCamera').onclick = async () => {
  if (!window.Html5Qrcode) { toast('Bibliothèque de scan non chargée (pas d\'Internet ?) : collez le code', 'ko'); return; }
  if (etat.camera) { await etat.camera.stop(); etat.camera = null; $('#btnCamera').textContent = 'Activer la caméra'; return; }
  etat.camera = new Html5Qrcode('lecteur');
  let dernier = '', instant = 0;
  try {
    await etat.camera.start({ facingMode: 'environment' }, { fps: 10, qrbox: 230 }, texte => {
      if (texte === dernier && Date.now() - instant < 4000) return; // évite les doubles lectures
      dernier = texte; instant = Date.now();
      envoyerScan(texte);
    });
    $('#btnCamera').textContent = 'Arrêter la caméra';
  } catch (e) {
    etat.camera = null;
    toast('Caméra indisponible : ' + e + ' (HTTPS requis sur téléphone)', 'ko');
  }
};

/* ---------- Navigation ---------- */
const VUES = {
  evenements: async () => { await chargerReferences(); await chargerEvenements(); },
  clubs: chargerClubs, salles: chargerSalles, classement: chargerClassement,
  qr: async () => { await chargerProfil(); await rafraichirQr(); },
  scanner: preparerScanner,
};
async function naviguer() {
  let vue = (location.hash || '#evenements').slice(1);
  if (!VUES[vue] || (vue === 'qr' && etat.moi?.role !== 'ETUDIANT') || (vue === 'scanner' && !estOfficer())) vue = 'evenements';
  document.querySelectorAll('.vue').forEach(s => s.hidden = s.id !== 'vue-' + vue);
  document.querySelectorAll('#menu a').forEach(a => a.classList.toggle('actif', a.dataset.vue === vue));
  if (vue !== 'qr') clearTimeout(etat.timerQr);
  if (vue !== 'scanner' && etat.camera) { etat.camera.stop().catch(() => {}); etat.camera = null; $('#btnCamera').textContent = 'Activer la caméra'; }
  try { await VUES[vue](); } catch (e) { toast(e.message, 'ko'); }
}
window.addEventListener('hashchange', naviguer);

if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => {});
majSession();
naviguer();
