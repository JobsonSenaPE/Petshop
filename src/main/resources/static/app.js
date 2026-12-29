'use strict';

const state = {
  token: sessionStorage.getItem('petshopToken') || '',
  user: JSON.parse(sessionStorage.getItem('petshopUser') || 'null'),
  tutors: [],
  animals: [],
  services: [],
  employees: []
};

const $ = (id) => document.getElementById(id);
const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

const statusLabels = {
  SCHEDULED: 'Agendado',
  CONFIRMED: 'Confirmado',
  IN_PROGRESS: 'Em andamento',
  COMPLETED: 'Concluído',
  CANCELLED: 'Cancelado',
  NO_SHOW: 'Não compareceu'
};

const speciesLabels = {
  DOG: 'Cão', CAT: 'Gato', BIRD: 'Ave', RABBIT: 'Coelho', HAMSTER: 'Hamster', OTHER: 'Outro'
};

function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#039;');
}

function basicToken(username, password) {
  const bytes = new TextEncoder().encode(`${username}:${password}`);
  let binary = '';
  bytes.forEach((byte) => { binary += String.fromCharCode(byte); });
  return btoa(binary);
}

async function api(path, options = {}) {
  const headers = { ...(options.headers || {}) };
  if (state.token) headers.Authorization = `Basic ${state.token}`;
  if (options.body) headers['Content-Type'] = 'application/json';
  const response = await fetch(path, { ...options, headers });
  if (response.status === 204) return null;
  const text = await response.text();
  let data = null;
  if (text) {
    try { data = JSON.parse(text); } catch { data = { message: text }; }
  }
  if (!response.ok) {
    if (response.status === 401 && state.token) logout(false);
    throw new Error(data?.message || `Erro ${response.status} ao acessar o servidor.`);
  }
  return data;
}

function showMessage(message, type = 'success') {
  const box = $('message');
  box.textContent = message;
  box.className = `message ${type}`;
  box.classList.remove('hidden');
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function clearMessage() {
  $('message').classList.add('hidden');
}

function handleError(error) {
  showMessage(error.message || 'Algo deu errado. Tente novamente.', 'error');
}

function isAdmin() {
  return state.user?.role === 'ADMIN';
}

function setAuthenticated(user, token) {
  state.user = user;
  state.token = token;
  sessionStorage.setItem('petshopToken', token);
  sessionStorage.setItem('petshopUser', JSON.stringify(user));
  $('loginSection').classList.add('hidden');
  $('appSection').classList.remove('hidden');
  $('sessionBox').classList.remove('hidden');
  $('sessionUser').textContent = `${user.fullName} · ${user.role === 'ADMIN' ? 'Administrador' : 'Funcionário'}`;
  $('employeesTab').classList.toggle('hidden', !isAdmin());
}

function logout(show = true) {
  state.token = '';
  state.user = null;
  sessionStorage.removeItem('petshopToken');
  sessionStorage.removeItem('petshopUser');
  $('loginSection').classList.remove('hidden');
  $('appSection').classList.add('hidden');
  $('sessionBox').classList.add('hidden');
  if (show) showMessage('Sessão encerrada.');
}

async function loadInitialData() {
  const today = new Date().toISOString().slice(0, 10);
  $('agendaDate').value = today;
  $('slotsDate').value = today;
  const tomorrow = new Date(Date.now() + 24 * 60 * 60 * 1000);
  tomorrow.setHours(9, 0, 0, 0);
  $('appointmentDateTime').value = toLocalInputValue(tomorrow);
  await Promise.all([loadServices(), loadTutorsAndAnimals()]);
  await loadAgenda();
  if (isAdmin()) await loadEmployees();
}

async function loadServices() {
  state.services = await api('/api/public/services');
  $('appointmentService').innerHTML = state.services.map((service) =>
    `<option value="${escapeHtml(service.code)}">${escapeHtml(service.label)} — ${money.format(service.price)}</option>`
  ).join('');
}

async function loadTutorsAndAnimals() {
  [state.tutors, state.animals] = await Promise.all([
    api('/api/employee/tutors'),
    api('/api/employee/animals')
  ]);
  renderTutorOptions();
  renderTutors();
  renderAnimals();
  renderAppointmentAnimals();
}

function tutorOptions(selectedId = '') {
  if (!state.tutors.length) return '<option value="">Cadastre um tutor primeiro</option>';
  return state.tutors.map((tutor) =>
    `<option value="${tutor.id}" ${String(tutor.id) === String(selectedId) ? 'selected' : ''}>${escapeHtml(tutor.name)} · ${escapeHtml(tutor.phone)}</option>`
  ).join('');
}

function renderTutorOptions() {
  $('animalTutor').innerHTML = tutorOptions($('animalTutor').value);
  $('appointmentTutor').innerHTML = tutorOptions($('appointmentTutor').value);
  $('historyTutor').innerHTML = tutorOptions($('historyTutor').value);
}

function renderTutors() {
  $('tutorList').innerHTML = state.tutors.length ? state.tutors.map((tutor) => `
    <article class="item">
      <div class="item-header">
        <div>
          <h4>${escapeHtml(tutor.name)}</h4>
          <p class="meta">CPF ${escapeHtml(tutor.cpf)} · ${escapeHtml(tutor.phone)}</p>
          <p class="meta">${escapeHtml(tutor.email || 'Sem email')}</p>
        </div>
        ${isAdmin() ? `<div class="actions">
          <button type="button" class="button secondary small" data-edit-tutor="${tutor.id}">Editar</button>
          <button type="button" class="button danger small" data-delete-tutor="${tutor.id}">Excluir</button>
        </div>` : ''}
      </div>
    </article>`).join('') : '<div class="empty">Nenhum tutor cadastrado.</div>';
}

function tutorName(id) {
  return state.tutors.find((tutor) => tutor.id === id)?.name || `Tutor #${id}`;
}

function renderAnimals() {
  $('animalList').innerHTML = state.animals.length ? state.animals.map((animal) => `
    <article class="item">
      <div class="item-header">
        <div>
          <h4>${escapeHtml(animal.name)}</h4>
          <p class="meta">${escapeHtml(speciesLabels[animal.species] || animal.species)} · ${escapeHtml(animal.breed)} · ${animal.age} ano(s)</p>
          <p class="meta">Tutor: ${escapeHtml(tutorName(animal.tutorId))}</p>
          ${animal.observations ? `<p class="meta">${escapeHtml(animal.observations)}</p>` : ''}
        </div>
        ${isAdmin() ? `<div class="actions">
          <button type="button" class="button secondary small" data-edit-animal="${animal.id}">Editar</button>
          <button type="button" class="button danger small" data-delete-animal="${animal.id}">Excluir</button>
        </div>` : ''}
      </div>
    </article>`).join('') : '<div class="empty">Nenhum animal cadastrado.</div>';
}

function renderAppointmentAnimals() {
  const tutorId = Number($('appointmentTutor').value);
  const animals = state.animals.filter((animal) => animal.tutorId === tutorId);
  $('appointmentAnimal').innerHTML = animals.length
    ? animals.map((animal) => `<option value="${animal.id}">${escapeHtml(animal.name)} · ${escapeHtml(animal.breed)}</option>`).join('')
    : '<option value="">Cadastre um animal para este tutor</option>';
}

async function loadAgenda() {
  const date = $('agendaDate').value;
  const department = $('agendaDepartment').value;
  const path = department
    ? `/api/employee/appointments/date/${date}/department/${encodeURIComponent(department)}`
    : `/api/employee/appointments/date/${date}`;
  const appointments = await api(path);
  $('agendaList').innerHTML = appointments.length
    ? appointments.map(renderAppointment).join('')
    : '<div class="empty">Nenhum atendimento nesta data.</div>';
}

function badgeClass(status) {
  if (status === 'CANCELLED' || status === 'NO_SHOW') return 'badge cancelled';
  if (status === 'COMPLETED') return 'badge completed';
  if (status === 'IN_PROGRESS') return 'badge progress';
  return 'badge';
}

function serviceLabel(code) {
  return state.services.find((service) => service.code === code)?.label || code;
}

function renderAppointment(appointment) {
  const actions = [];
  if (appointment.status === 'SCHEDULED') {
    actions.push(`<button type="button" class="button secondary small" data-appointment-action="confirm" data-id="${appointment.id}">Confirmar</button>`);
  }
  if (['SCHEDULED', 'CONFIRMED'].includes(appointment.status)) {
    actions.push(`<button type="button" class="button primary small" data-appointment-action="start" data-id="${appointment.id}">Iniciar</button>`);
    actions.push(`<button type="button" class="button danger small" data-appointment-action="cancel" data-id="${appointment.id}">Cancelar</button>`);
  }
  if (appointment.status === 'IN_PROGRESS') {
    actions.push(`<button type="button" class="button primary small" data-appointment-action="complete" data-id="${appointment.id}">Concluir</button>`);
  }
  if (['SCHEDULED', 'CONFIRMED', 'IN_PROGRESS', 'COMPLETED'].includes(appointment.status)
      || (appointment.status === 'CANCELLED' && appointment.cancellationFeeApplied)) {
    actions.push(`<button type="button" class="button secondary small" data-payment="${appointment.id}" data-price="${appointment.price}" data-fee="${appointment.cancellationFee || 0}" data-cancelled="${appointment.status === 'CANCELLED'}">Pagamento</button>`);
  }

  return `
    <article class="item">
      <div class="item-header">
        <div>
          <h3>${escapeHtml(appointment.animalName)} · ${escapeHtml(serviceLabel(appointment.serviceType))}</h3>
          <p class="meta">${dateTime.format(new Date(appointment.scheduledDateTime))} · ${escapeHtml(appointment.department)}</p>
          <p class="meta">Tutor: ${escapeHtml(appointment.tutorName)}</p>
          ${appointment.notes ? `<p class="meta">${escapeHtml(appointment.notes)}</p>` : ''}
          ${appointment.cancellationFeeApplied ? `<p class="meta">Taxa de cancelamento: <strong>${money.format(appointment.cancellationFee)}</strong></p>` : ''}
        </div>
        <div>
          <span class="${badgeClass(appointment.status)}">${escapeHtml(statusLabels[appointment.status] || appointment.status)}</span>
          <p class="price">${money.format(appointment.price)}</p>
        </div>
      </div>
      ${actions.length ? `<div class="actions">${actions.join('')}</div>` : ''}
    </article>`;
}

async function loadEmployees() {
  if (!isAdmin()) return;
  state.employees = await api('/api/admin/employees');
  $('employeeList').innerHTML = state.employees.length ? state.employees.map((employee) => `
    <article class="item">
      <div class="item-header">
        <div>
          <h4>${escapeHtml(employee.fullName)}</h4>
          <p class="meta">@${escapeHtml(employee.username)} · ${escapeHtml(employee.email)}</p>
          <p class="meta">${escapeHtml(employee.department)} · ${employee.role === 'ADMIN' ? 'Administrador' : 'Funcionário'} · ${employee.enabled ? 'Ativo' : 'Inativo'}</p>
        </div>
        <div class="actions">
          <button type="button" class="button secondary small" data-toggle-employee="${employee.id}">${employee.enabled ? 'Desativar' : 'Ativar'}</button>
          <button type="button" class="button secondary small" data-reset-password="${employee.id}">Nova senha</button>
        </div>
      </div>
    </article>`).join('') : '<div class="empty">Nenhum funcionário cadastrado.</div>';
}

function toLocalInputValue(date) {
  const pad = (value) => String(value).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function resetTutorForm() {
  $('tutorForm').reset();
  $('tutorId').value = '';
  $('tutorFormTitle').textContent = 'Novo tutor';
  $('cancelTutorEdit').classList.add('hidden');
}

function resetAnimalForm() {
  $('animalForm').reset();
  $('animalId').value = '';
  $('animalFormTitle').textContent = 'Novo animal';
  $('cancelAnimalEdit').classList.add('hidden');
  renderTutorOptions();
}

document.querySelectorAll('[data-tab]').forEach((button) => {
  button.addEventListener('click', () => {
    document.querySelectorAll('[data-tab]').forEach((item) => item.classList.remove('active'));
    document.querySelectorAll('.tab-panel').forEach((panel) => panel.classList.add('hidden'));
    button.classList.add('active');
    $(`tab-${button.dataset.tab}`).classList.remove('hidden');
    clearMessage();
  });
});

$('loginForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  const username = $('loginUsername').value.trim().toLowerCase();
  const token = basicToken(username, $('loginPassword').value);
  state.token = token;
  try {
    const user = await api('/api/employee/auth/me');
    setAuthenticated(user, token);
    $('loginPassword').value = '';
    await loadInitialData();
    showMessage(`Bem-vindo(a), ${user.fullName}.`);
  } catch (error) {
    state.token = '';
    handleError(error);
  }
});

$('logoutButton').addEventListener('click', () => logout());
$('agendaFilter').addEventListener('submit', async (event) => {
  event.preventDefault();
  try { await loadAgenda(); } catch (error) { handleError(error); }
});
$('refreshAgenda').addEventListener('click', async () => {
  try { await loadAgenda(); } catch (error) { handleError(error); }
});
$('appointmentTutor').addEventListener('change', renderAppointmentAnimals);

$('tutorForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  const id = $('tutorId').value;
  const payload = {
    name: $('tutorName').value,
    cpf: $('tutorCpf').value,
    phone: $('tutorPhone').value,
    email: $('tutorEmail').value || null
  };
  try {
    await api(id ? `/api/admin/tutors/${id}` : '/api/employee/tutors', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(payload)
    });
    resetTutorForm();
    await loadTutorsAndAnimals();
    showMessage('Tutor salvo com sucesso.');
  } catch (error) { handleError(error); }
});

$('animalForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  const id = $('animalId').value;
  const payload = {
    tutorId: Number($('animalTutor').value),
    name: $('animalName').value,
    species: $('animalSpecies').value,
    breed: $('animalBreed').value,
    age: Number($('animalAge').value),
    weight: $('animalWeight').value ? Number($('animalWeight').value) : null,
    observations: $('animalObservations').value || null
  };
  try {
    await api(id ? `/api/admin/animals/${id}` : '/api/employee/animals', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(payload)
    });
    resetAnimalForm();
    await loadTutorsAndAnimals();
    showMessage('Animal salvo com sucesso.');
  } catch (error) { handleError(error); }
});

$('cancelTutorEdit').addEventListener('click', resetTutorForm);
$('cancelAnimalEdit').addEventListener('click', resetAnimalForm);

$('appointmentForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  try {
    await api('/api/employee/appointments', {
      method: 'POST',
      body: JSON.stringify({
        tutorId: Number($('appointmentTutor').value),
        animalId: Number($('appointmentAnimal').value),
        serviceType: $('appointmentService').value,
        scheduledDateTime: $('appointmentDateTime').value,
        notes: $('appointmentNotes').value || null
      })
    });
    $('agendaDate').value = $('appointmentDateTime').value.slice(0, 10);
    await loadAgenda();
    document.querySelector('[data-tab="agenda"]').click();
    showMessage('Agendamento criado com sucesso.');
  } catch (error) { handleError(error); }
});

$('loadSlots').addEventListener('click', async () => {
  const date = $('slotsDate').value;
  const animalId = $('appointmentAnimal').value;
  if (!date) return;
  const from = `${date}T00:00:00`;
  const next = new Date(`${date}T00:00:00`);
  next.setDate(next.getDate() + 1);
  const to = `${next.toISOString().slice(0, 10)}T00:00:00`;
  const query = new URLSearchParams({ from, to });
  if (animalId) query.set('animalId', animalId);
  try {
    const slots = await api(`/api/employee/appointments/available-slots?${query}`);
    $('slotsList').innerHTML = slots.length
      ? slots.map((slot) => `<button type="button" class="slot-button" data-slot="${slot}">${new Date(slot).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })}</button>`).join('')
      : '<div class="empty">Nenhum horário futuro disponível nesta data.</div>';
  } catch (error) { handleError(error); }
});

$('historyForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  const tutorId = $('historyTutor').value;
  try {
    const [total, history] = await Promise.all([
      api(`/api/employee/payments/tutor/${tutorId}/total-spent`),
      api(`/api/employee/payments/tutor/${tutorId}/history`)
    ]);
    $('historySummary').textContent = `Total gasto: ${money.format(total.totalSpent)}${total.vip ? ' · Cliente VIP' : ''}`;
    $('historyList').innerHTML = history.length ? history.map((record) => `
      <article class="item">
        <div class="item-header">
          <div>
            <h3>${escapeHtml(record.animalName)} · ${escapeHtml(record.serviceType)}</h3>
            <p class="meta">${dateTime.format(new Date(record.recordedAt))} · ${escapeHtml(record.paymentMethod)}</p>
            <p class="meta">Registrado por ${escapeHtml(record.employeeUsername || 'equipe')}</p>
          </div>
          <p class="price">${money.format(record.amountPaid)}</p>
        </div>
      </article>`).join('') : '<div class="empty">Nenhum pagamento registrado para este tutor.</div>';
  } catch (error) { handleError(error); }
});

$('employeeForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  try {
    await api('/api/admin/employees', {
      method: 'POST',
      body: JSON.stringify({
        fullName: $('employeeName').value,
        username: $('employeeUsername').value,
        email: $('employeeEmail').value,
        password: $('employeePassword').value,
        department: $('employeeDepartment').value,
        role: $('employeeRole').value
      })
    });
    event.target.reset();
    await loadEmployees();
    showMessage('Funcionário criado com sucesso.');
  } catch (error) { handleError(error); }
});

$('paymentForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  try {
    const result = await api('/api/employee/payments', {
      method: 'POST',
      body: JSON.stringify({
        appointmentId: Number($('paymentAppointmentId').value),
        paymentMethod: $('paymentMethod').value,
        discount: Number($('paymentDiscount').value || 0),
        notes: $('paymentNotes').value || null
      })
    });
    $('paymentDialog').close();
    await loadAgenda();
    showMessage(`Pagamento de ${money.format(result.amountPaid)} registrado.`);
  } catch (error) { handleError(error); }
});

$('closePayment').addEventListener('click', () => $('paymentDialog').close());

document.addEventListener('click', async (event) => {
  const slot = event.target.closest('[data-slot]');
  if (slot) {
    $('appointmentDateTime').value = slot.dataset.slot.slice(0, 16);
    return;
  }

  const editTutor = event.target.closest('[data-edit-tutor]');
  if (editTutor) {
    const tutor = state.tutors.find((item) => item.id === Number(editTutor.dataset.editTutor));
    if (!tutor) return;
    $('tutorId').value = tutor.id;
    $('tutorName').value = tutor.name;
    $('tutorCpf').value = tutor.cpf;
    $('tutorPhone').value = tutor.phone;
    $('tutorEmail').value = tutor.email || '';
    $('tutorFormTitle').textContent = 'Editar tutor';
    $('cancelTutorEdit').classList.remove('hidden');
    return;
  }

  const deleteTutor = event.target.closest('[data-delete-tutor]');
  if (deleteTutor && confirm('Excluir este tutor e seus animais sem histórico?')) {
    try {
      await api(`/api/admin/tutors/${deleteTutor.dataset.deleteTutor}`, { method: 'DELETE' });
      await loadTutorsAndAnimals();
      showMessage('Tutor excluído.');
    } catch (error) { handleError(error); }
    return;
  }

  const editAnimal = event.target.closest('[data-edit-animal]');
  if (editAnimal) {
    const animal = state.animals.find((item) => item.id === Number(editAnimal.dataset.editAnimal));
    if (!animal) return;
    $('animalId').value = animal.id;
    $('animalTutor').value = animal.tutorId;
    $('animalName').value = animal.name;
    $('animalSpecies').value = animal.species;
    $('animalBreed').value = animal.breed;
    $('animalAge').value = animal.age;
    $('animalWeight').value = animal.weight || '';
    $('animalObservations').value = animal.observations || '';
    $('animalFormTitle').textContent = 'Editar animal';
    $('cancelAnimalEdit').classList.remove('hidden');
    return;
  }

  const deleteAnimal = event.target.closest('[data-delete-animal]');
  if (deleteAnimal && confirm('Excluir este animal sem histórico?')) {
    try {
      await api(`/api/admin/animals/${deleteAnimal.dataset.deleteAnimal}`, { method: 'DELETE' });
      await loadTutorsAndAnimals();
      showMessage('Animal excluído.');
    } catch (error) { handleError(error); }
    return;
  }

  const payment = event.target.closest('[data-payment]');
  if (payment) {
    const cancelled = payment.dataset.cancelled === 'true';
    $('paymentAppointmentId').value = payment.dataset.payment;
    $('paymentDiscount').value = '0';
    $('paymentDiscount').disabled = cancelled;
    $('paymentNotes').value = '';
    $('paymentSummary').textContent = cancelled
      ? `Taxa de cancelamento: ${money.format(Number(payment.dataset.fee))}`
      : `Valor do serviço: ${money.format(Number(payment.dataset.price))}. O desconto será abatido pelo servidor.`;
    $('paymentDialog').showModal();
    return;
  }

  const action = event.target.closest('[data-appointment-action]');
  if (action) {
    const id = action.dataset.id;
    const type = action.dataset.appointmentAction;
    try {
      if (type === 'cancel') {
        const reason = prompt('Motivo do cancelamento:');
        if (!reason || reason.trim().length < 5) {
          showMessage('Informe um motivo com pelo menos 5 caracteres.', 'error');
          return;
        }
        const result = await api(`/api/employee/appointments/${id}/cancel`, {
          method: 'POST',
          body: JSON.stringify({ reason })
        });
        await loadAgenda();
        showMessage(result.cancellationFeeApplied
          ? `Agendamento cancelado com taxa de ${money.format(result.cancellationFee)}.`
          : 'Agendamento cancelado sem taxa.');
      } else {
        await api(`/api/employee/appointments/${id}/${type}`, { method: 'PUT' });
        await loadAgenda();
        showMessage('Agenda atualizada.');
      }
    } catch (error) { handleError(error); }
    return;
  }

  const toggleEmployee = event.target.closest('[data-toggle-employee]');
  if (toggleEmployee) {
    const employee = state.employees.find((item) => item.id === Number(toggleEmployee.dataset.toggleEmployee));
    if (!employee) return;
    try {
      await api(`/api/admin/employees/${employee.id}`, {
        method: 'PUT',
        body: JSON.stringify({
          email: employee.email,
          fullName: employee.fullName,
          department: employee.department,
          role: employee.role,
          enabled: !employee.enabled
        })
      });
      await loadEmployees();
      showMessage('Funcionário atualizado.');
    } catch (error) { handleError(error); }
    return;
  }

  const resetPassword = event.target.closest('[data-reset-password]');
  if (resetPassword) {
    const newPassword = prompt('Nova senha temporária (mínimo de 8 caracteres):');
    if (!newPassword) return;
    try {
      await api(`/api/admin/employees/${resetPassword.dataset.resetPassword}/password`, {
        method: 'PUT',
        body: JSON.stringify({ newPassword })
      });
      showMessage('Senha redefinida.');
    } catch (error) { handleError(error); }
  }
});

(async function restoreSession() {
  if (!state.token || !state.user) return;
  try {
    const user = await api('/api/employee/auth/me');
    setAuthenticated(user, state.token);
    await loadInitialData();
  } catch {
    logout(false);
  }
})();
