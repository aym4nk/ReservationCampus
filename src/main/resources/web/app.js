// Les fonctions de cette page appellent l'API Java et mettent à jour les vues.
const $ = id => document.getElementById(id);
let users = [];
let resources = [];
let reservations = [];
let selectedReservation = null;

function dateToInput(date) {
    const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
    return localDate.toISOString().slice(0, 10);
}

function showMessage(message, isError = false) {
    $('notice').textContent = message;
    $('notice').className = isError ? 'error' : '';
}

async function api(operation, ...args) {
    const response = await fetch('/api', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ op: operation, args: args })
    });
    const result = await response.json();
    if (!response.ok || result.error) {
        throw new Error(result.error || 'Erreur du serveur');
    }
    return result.value;
}

function runButton(id, action) {
    $(id).addEventListener('click', async () => {
        try {
            showMessage('');
            await action();
        } catch (error) {
            showMessage(error.message, true);
        }
    });
}

function fillSelect(id, items, labelForItem) {
    const select = $(id);
    const oldValue = select.value;
    select.replaceChildren();

    items.forEach(item => {
        const option = document.createElement('option');
        option.value = item.id;
        option.textContent = labelForItem(item);
        select.append(option);
    });

    const oldValueStillExists = items.some(item => String(item.id) === oldValue);
    if (oldValueStillExists) select.value = oldValue;
}

function resourceName(id) {
    const resource = resources.find(item => item.id === id);
    return resource ? resource.nom : '#' + id;
}

function userName(id) {
    const user = users.find(item => item.id === id);
    return user ? user.nom : '#' + id;
}

function selectedUserId() {
    return Number($('user').value);
}

function currentRole() {
    const user = users.find(item => item.id === selectedUserId());
    return user ? user.role : 'DEMANDEUR';
}

// Chaque profil dispose de sa propre navigation.
function applyRole(navigateToHome = false) {
    const role = currentRole();
    const requester = role === 'DEMANDEUR';
    const admin = role === 'ADMIN';
    const manager = role === 'GESTIONNAIRE';
    const planningLabel = requester ? 'Mes demandes' : manager ? 'Validation' : 'Planning';

    $('planningNavLabel').textContent = planningLabel;
    document.querySelector('nav button[data-page="search"]').hidden = !requester;
    document.querySelector('nav button[data-page="admin"]').hidden = !admin;
    $('approve').hidden = requester;
    $('reject').hidden = requester;
    $('edit').hidden = !requester;
    $('newRequest').hidden = !requester;

    const heroTitle = document.querySelector('.hero h1');
    const heroText = document.querySelector('.hero-copy p');
    heroTitle.textContent = manager ? 'Validation des demandes' : 'Le campus, organisé.';
    heroText.textContent = manager
        ? 'Consultez les demandes et confirmez ou refusez les créneaux proposés.'
        : 'Visualisez les disponibilités et pilotez les réservations de vos espaces universitaires.';
    document.querySelector('.metric-icon.amber').closest('article').hidden = requester;
    if (navigateToHome) {
        const home = document.querySelector('nav button[data-page="' + (admin ? 'admin' : 'planning') + '"]');
        changePage(home);
    }
}

function updatePlanningActions() {
    const role = currentRole();
    const status = selectedReservation ? selectedReservation.statut : null;
    const pending = status === 'EN_ATTENTE';
    const active = pending || status === 'CONFIRMEE';
    const canReview = role === 'GESTIONNAIRE' || role === 'ADMIN';
    const ownsRequest = selectedReservation
        && selectedReservation.utilisateurId === selectedUserId();

    $('approve').hidden = !(canReview && pending);
    $('reject').hidden = !(canReview && pending);
    $('cancel').hidden = !(active && (canReview || ownsRequest));
    $('edit').hidden = !(pending && ownsRequest);
    $('planningActions').hidden = !active;
}

function planningRange() {
    const firstDay = new Date($('planDate').value + 'T00:00:00');
    const numberOfDays = Number($('period').value);
    if (numberOfDays === 7) {
        firstDay.setDate(firstDay.getDate() - (firstDay.getDay() + 6) % 7);
    }
    const lastDay = new Date(firstDay);
    lastDay.setDate(lastDay.getDate() + numberOfDays);
    return { firstDay, lastDay, numberOfDays };
}

function reservationsInRange() {
    const range = planningRange();
    return reservations
        .filter(item => currentRole() !== 'DEMANDEUR' || item.utilisateurId === selectedUserId())
        .filter(item => new Date(item.debut) < range.lastDay && new Date(item.fin) > range.firstDay)
        .sort((a, b) => a.debut.localeCompare(b.debut));
}

function createReservationCard(item) {
    const card = document.createElement('button');
    card.className = 'booking-card ' + item.statut.toLowerCase();

    const time = document.createElement('strong');
    time.textContent = item.debut.slice(11, 16) + ' – ' + item.fin.slice(11, 16);
    const room = document.createElement('span');
    room.textContent = resourceName(item.ressourceId);
    const status = document.createElement('small');
    status.textContent = item.statut.replace('_', ' ');
    card.append(time, room, status);
    card.onclick = () => {
        selectedReservation = item;
        updatePlanningActions();
        document.querySelectorAll('.booking-card').forEach(button => button.classList.remove('selected'));
        card.classList.add('selected');
        showMessage('Sélection : ' + resourceName(item.ressourceId) + ' · ' + userName(item.utilisateurId));
    };
    return card;
}

// Le calendrier affiche une colonne par jour et les demandes dans chaque colonne.
function renderCalendar(items) {
    const calendar = $('calendar');
    calendar.replaceChildren();
    const range = planningRange();

    for (let dayIndex = 0; dayIndex < range.numberOfDays; dayIndex++) {
        const day = new Date(range.firstDay);
        day.setDate(day.getDate() + dayIndex);
        const dateText = dateToInput(day);
        const dayItems = items.filter(item => item.debut.slice(0, 10) === dateText);

        const column = document.createElement('section');
        column.className = 'calendar-day';
        const heading = document.createElement('h3');
        heading.textContent = day.toLocaleDateString('fr-FR', {
            weekday: 'long', day: 'numeric', month: 'short'
        });
        column.append(heading);

        if (dayItems.length === 0) {
            const empty = document.createElement('p');
            empty.className = 'empty-day';
            empty.textContent = 'Aucune réservation';
            column.append(empty);
        } else {
            dayItems.forEach(item => column.append(createReservationCard(item)));
        }
        calendar.append(column);
    }
}

function renderTable(items) {
    const body = $('rows');
    body.replaceChildren();

    items.forEach(item => {
        const row = document.createElement('tr');
        const choose = document.createElement('input');
        choose.type = 'radio';
        choose.name = 'reservation';
        choose.onchange = () => {
            selectedReservation = item;
            updatePlanningActions();
        };

        const radioCell = document.createElement('td');
        radioCell.append(choose);
        row.append(radioCell);

        const values = [
            resourceName(item.ressourceId),
            userName(item.utilisateurId),
            item.debut.replace('T', ' '),
            item.fin.replace('T', ' '),
            item.motif,
            item.statut
        ];
        values.forEach(value => {
            const cell = document.createElement('td');
            cell.textContent = value;
            row.append(cell);
        });
        body.append(row);
    });

    if (items.length === 0) {
        const row = document.createElement('tr');
        const cell = document.createElement('td');
        cell.colSpan = 7;
        cell.textContent = 'Aucune réservation sur cette période.';
        row.append(cell);
        body.append(row);
    }
}

function renderPlanning() {
    const items = reservationsInRange();
    const range = planningRange();
    selectedReservation = null;
    updatePlanningActions();

    renderCalendar(items);
    renderTable(items);

    const confirmed = items.filter(item => item.statut === 'CONFIRMEE');
    const usedMinutes = confirmed.reduce((total, item) => {
        const start = Math.max(new Date(item.debut).getTime(), range.firstDay.getTime());
        const end = Math.min(new Date(item.fin).getTime(), range.lastDay.getTime());
        return total + Math.max(0, (end - start) / 60000);
    }, 0);

    $('nResources').textContent = resources.length;
    $('nConfirmed').textContent = confirmed.length;
    const availableMinutes = resources.length * 1440 * range.numberOfDays;
    const percent = availableMinutes ? usedMinutes * 100 / availableMinutes : 0;
    $('occupancy').textContent = percent.toFixed(1) + ' %';
}

function fillAdminForm() {
    const id = Number($('adminResource').value);
    const resource = resources.find(item => item.id === id);
    if (!resource) return;

    $('name').value = resource.nom;
    $('adminType').value = resource.type;
    $('adminCap').value = resource.capacite;
    $('location').value = resource.localisation;
    $('state').value = resource.etat;
}

async function reloadData() {
    users = await api('users');
    resources = await api('resources');
    reservations = await api('reservations');

    fillSelect('user', users, item => item.nom + ' · ' + item.role);
    fillSelect('resource', resources, item => item.nom + ' · ' + item.type);
    fillSelect('adminResource', resources, item => item.nom);
    applyRole();
    renderPlanning();
    fillAdminForm();

    const rules = await api('rules');
    $('max').value = rules.dureeMaxMinutes;
    $('delay').value = rules.delaiMinMinutes;
}

function newResource(id) {
    const resource = {
        id: id,
        nom: $('name').value.trim(),
        type: $('adminType').value,
        capacite: Number($('adminCap').value),
        localisation: $('location').value.trim(),
        etat: $('state').value
    };
    if (!resource.nom || !resource.localisation || resource.capacite < 1) {
        throw new Error('Complétez les champs de la ressource');
    }
    return resource;
}

function searchTimes() {
    return [
        $('date').value + 'T' + $('start').value,
        $('date').value + 'T' + $('end').value
    ];
}

function selectedReservationId() {
    if (!selectedReservation) throw new Error('Sélectionnez une réservation');
    return selectedReservation.id;
}

function changePage(button) {
    document.querySelectorAll('.page').forEach(page => {
        page.hidden = page.id !== button.dataset.page;
    });
    document.querySelectorAll('nav button').forEach(item => {
        item.classList.toggle('active', item === button);
    });
    const titles = { planning: $('planningNavLabel').textContent, search: 'Rechercher', admin: 'Administration' };
    $('heading').textContent = titles[button.dataset.page];
    showMessage('');
}

function movePlanning(days) {
    const date = new Date($('planDate').value + 'T00:00:00');
    date.setDate(date.getDate() + days * Number($('period').value));
    $('planDate').value = dateToInput(date);
    renderPlanning();
}

function wireNavigation() {
    document.querySelectorAll('nav button').forEach(button => {
        button.onclick = () => changePage(button);
    });
    $('planDate').onchange = renderPlanning;
    $('period').onchange = renderPlanning;
    $('previous').onclick = () => movePlanning(-1);
    $('next').onclick = () => movePlanning(1);
    $('adminResource').onchange = fillAdminForm;
    $('user').onchange = () => {
        applyRole(true);
        renderPlanning();
    };
    $('calendarView').onclick = () => {
        $('calendar').hidden = false;
        $('tableView').hidden = true;
        $('calendarView').className = 'active';
        $('listView').className = 'secondary';
    };
    $('listView').onclick = () => {
        $('calendar').hidden = true;
        $('tableView').hidden = false;
        $('calendarView').className = 'secondary';
        $('listView').className = 'active';
    };
}

async function findResources() {
    const times = searchTimes();
    const found = await api(
        'search', $('type').value || null, Number($('capacity').value), times[0], times[1]
    );
    fillSelect('resource', found, item => item.nom);
    $('matches').replaceChildren();

    found.forEach(resource => {
        const card = document.createElement('article');
        card.className = 'match';
        const heading = document.createElement('h3');
        heading.textContent = resource.nom;
        const details = document.createElement('p');
        details.textContent = resource.type + ' · ' + resource.localisation
            + ' · ' + resource.capacite + ' places';
        card.append(heading, details);
        $('matches').append(card);
    });
    showMessage(found.length + ' ressource(s) disponible(s).');
}

function wireBookingButtons() {
    runButton('find', findResources);
    runButton('submit', async () => {
        const times = searchTimes();
        if (!$('resource').value) throw new Error('Choisissez une ressource');
        await api('request', selectedUserId(), Number($('resource').value),
            times[0], times[1], $('motif').value);
        await reloadData();
        $('planDate').value = $('date').value;
        changePage(document.querySelector('nav button[data-page="planning"]'));
        renderPlanning();
        showMessage('Demande soumise.');
    });

    runButton('approve', () => changeReservation('CONFIRMEE'));
    runButton('reject', () => changeReservation('REFUSEE'));
    runButton('cancel', () => changeReservation('ANNULEE'));
    runButton('edit', editReservation);
}

async function changeReservation(status) {
    await api('change', selectedUserId(), selectedReservationId(), status);
    await reloadData();
    showMessage('Statut mis à jour.');
}

async function editReservation() {
    const id = selectedReservationId();
    const start = prompt('Début ISO', selectedReservation.debut);
    if (start === null) return;
    const end = prompt('Fin ISO', selectedReservation.fin);
    if (end === null) return;
    const reason = prompt('Motif', selectedReservation.motif);
    if (reason === null) return;
    await api('edit', selectedUserId(), id, start, end, reason);
    await reloadData();
    showMessage('Demande modifiée.');
}

function wireAdminButtons() {
    runButton('create', async () => {
        await api('saveResource', selectedUserId(), newResource(0));
        await reloadData();
        showMessage('Ressource créée.');
    });
    runButton('save', async () => {
        await api('saveResource', selectedUserId(), newResource(Number($('adminResource').value)));
        await reloadData();
        showMessage('Ressource enregistrée.');
    });
    runButton('rules', async () => {
        await api('setRules', selectedUserId(), Number($('max').value), Number($('delay').value));
        showMessage('Règles enregistrées.');
    });
    runButton('block', async () => {
        await api('block', selectedUserId(), Number($('adminResource').value),
            $('blockStart').value, $('blockEnd').value, $('blockReason').value);
        showMessage('Indisponibilité ajoutée.');
    });
    runButton('equip', async () => {
        await api('equipment', selectedUserId(), Number($('adminResource').value),
            $('equipName').value, Number($('qty').value));
        showMessage('Équipement ajouté.');
    });
}

function parseCsvLine(line) {
    const fields = [];
    let value = '';
    let insideQuotes = false;
    for (let i = 0; i < line.length; i++) {
        const character = line[i];
        if (character === '"' && insideQuotes && line[i + 1] === '"') {
            value += '"';
            i++;
        } else if (character === '"') {
            insideQuotes = !insideQuotes;
        } else if (character === ';' && !insideQuotes) {
            fields.push(value);
            value = '';
        } else {
            value += character;
        }
    }
    if (insideQuotes) throw new Error('Guillemets CSV invalides');
    fields.push(value);
    return fields;
}

async function importResources(event) {
    try {
        const file = event.target.files[0];
        if (!file) return;
        const text = (await file.text()).replace(/^\uFEFF/, '');
        const lines = text.split(/\r?\n/).filter(line => line.trim());
        if (lines.shift() !== 'id;nom;type;capacite;localisation;etat') {
            throw new Error('En-tête CSV invalide');
        }
        const ids = new Set();
        const imported = lines.map(line => {
            const row = parseCsvLine(line);
            const id = Number(row[0]);
            const capacity = Number(row[3]);
            if (row.length !== 6 || !Number.isInteger(id) || id < 1
                    || ids.has(id) || !Number.isInteger(capacity) || capacity < 1) {
                throw new Error('Ligne CSV invalide');
            }
            ids.add(id);
            return {
                id: id, nom: row[1], type: row[2], capacite: capacity,
                localisation: row[4], etat: row[5]
            };
        });
        await api('import', selectedUserId(), imported);
        await reloadData();
        showMessage('Import terminé.');
    } catch (error) {
        showMessage(error.message, true);
    } finally {
        event.target.value = '';
    }
}

function exportPlanning() {
    const quote = value => '"' + String(value).replaceAll('"', '""') + '"';
    const header = 'id;ressourceId;utilisateurId;debut;fin;motif;statut';
    const lines = reservationsInRange().map(item => [
        item.id, item.ressourceId, item.utilisateurId, item.debut,
        item.fin, item.motif, item.statut
    ].map(quote).join(';'));
    const blob = new Blob([header + '\n' + lines.join('\n')], { type: 'text/csv;charset=utf-8' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = 'planning-' + $('planDate').value + '.csv';
    link.click();
    URL.revokeObjectURL(link.href);
}

async function startPage() {
    $('todayLabel').textContent = new Date().toLocaleDateString('fr-FR', {
        weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'
    });
    const updateClock = () => {
        const now = new Date();
        $('liveClock').textContent = now.toLocaleTimeString('fr-FR', {
            hour: '2-digit', minute: '2-digit', second: '2-digit'
        });
        $('liveClock').dateTime = now.toISOString();
    };
    updateClock();
    setInterval(updateClock, 1000);
    const hero = document.querySelector('.hero');
    if (window.matchMedia('(pointer: fine) and (prefers-reduced-motion: no-preference)').matches) {
        hero.addEventListener('pointermove', event => {
            const bounds = hero.getBoundingClientRect();
            hero.style.setProperty('--spot-x', ((event.clientX - bounds.left) / bounds.width * 100) + '%');
            hero.style.setProperty('--spot-y', ((event.clientY - bounds.top) / bounds.height * 100) + '%');
        });
        hero.addEventListener('pointerleave', () => {
            hero.style.removeProperty('--spot-x');
            hero.style.removeProperty('--spot-y');
        });
    }
    $('newRequest').onclick = () => {
        changePage(document.querySelector('nav button[data-page="search"]'));
    };
    $('planDate').value = dateToInput(new Date());
    $('date').value = dateToInput(new Date(Date.now() + 86400000));
    wireNavigation();
    wireBookingButtons();
    wireAdminButtons();
    $('import').onchange = importResources;
    runButton('export', exportPlanning);

    try {
        await reloadData();
    } catch (error) {
        showMessage('Connexion MySQL requise. ' + error.message, true);
    }
}

startPage();
