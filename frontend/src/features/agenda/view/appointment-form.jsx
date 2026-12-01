import './appointment-form.css';
import { Clock } from 'lucide-react';
import { Field, ErrorNotice, FormFooter, Button, useModalClose } from '@/shared/view';
import { dateKey, isAdmin, isDentist, money } from '@/shared/model';
import { appointmentStatuses, needsStatusUpdate, paymentMethods } from '../model/appointment.js';
import { useAppointmentFormViewModel } from '../viewmodel/useAppointmentFormViewModel.js';

export function AppointmentForm({ appointment, initialDate, initialTime, patients, procedures, settings, user, onSave, onCancel, onDelete }) {
    const { busy, error, submit, procedure, procedureId, setProcedureId } = useAppointmentFormViewModel({ appointment, procedures, onSave, onCancel });
    const requestClose = useModalClose({ confirm: false });
    return <form className="appointment-form" onSubmit={submit}>
        <ErrorNotice>{appointment && needsStatusUpdate(appointment, dateKey()) ? 'Esta consulta está vencida. Atualize o status para concluída ou cancelada.' : ''}</ErrorNotice>
        <ErrorNotice>{error}</ErrorNotice>
        <div className="form-grid">
            <Field label="Paciente" name="patientId" required>
                <select id="patientId" name="patientId" required defaultValue={appointment?.patientId || ''}>
                    <option value="" disabled>Selecione um paciente</option>
                    {patients.filter(p => p.status !== 'Inativo' || p.id === appointment?.patientId).map(p => <option value={p.id} key={p.id}>{p.name}</option>)}
                </select>
            </Field>
            <Field label="Dentista" name="dentist" required>
                <select id="dentist" name="dentist" required defaultValue={appointment?.dentist || (settings.dentists.includes(user.name) ? user.name : settings.dentists[0])}>
                    {settings.dentists.map(name => <option key={name}>{name}</option>)}
                </select>
            </Field>
        </div>
        <Field label="Procedimento" name="procedureId" required>
            <select id="procedureId" name="procedureId" required value={procedureId} onChange={event => setProcedureId(event.target.value)}>
                <option value="" disabled>Selecione um procedimento</option>
                {procedures.map(p => <option value={p.id} key={p.id}>{p.name}</option>)}
            </select>
        </Field>
        {procedure && <div className="procedure-preview">
            <span><Clock size={16} />{procedure.duration} minutos</span>
            {isAdmin(user) && <strong>{money(appointment?.procedureId === procedureId ? appointment.price : procedure.price)}</strong>}
        </div>}
        <div className="form-grid">
            <Field label="Data" name="date" type="date" required defaultValue={appointment?.date || initialDate || dateKey()} />
            <Field label="Horário" name="time" type="time" step="300" required defaultValue={appointment?.time || initialTime || '09:00'} hint={'Expediente: ' + settings.openTime + ' às ' + settings.closeTime} />
            <Field label="Status" name="status">
                <select id="status" name="status" defaultValue={appointment?.status || 'Confirmada'}>{appointmentStatuses.map(s => <option key={s}>{s}</option>)}</select>
            </Field>
            <Field label="Pagamento" name="payment">
                <select id="payment" name="payment" defaultValue={appointment?.payment || 'Pix'}>{paymentMethods.map(s => <option key={s}>{s}</option>)}</select>
            </Field>
        </div>
        {isAdmin(user) ? <div className="form-grid appointment-extra-fields">
            <Field label="Desconto (R$)" name="discount" type="number" min="0" step="0.01" max={procedure?.price} defaultValue={appointment?.discount || 0} />
            <Field label="Observações" name="notes">
                <textarea id="notes" name="notes" rows="2" defaultValue={appointment?.notes} placeholder="Informações adicionais para a consulta" />
            </Field>
        </div> : <Field label="Observações" name="notes">
            <textarea id="notes" name="notes" rows="2" defaultValue={appointment?.notes} placeholder="Informações adicionais para a consulta" />
        </Field>}
        <FormFooter onCancel={onCancel} busy={busy} label={appointment ? 'Salvar alterações' : 'Agendar consulta'} extra={appointment && !isDentist(user) && <Button type="button" variant="danger-ghost" className="push-right" onClick={() => requestClose(() => onDelete(appointment))}>Excluir consulta</Button>} />
    </form>;
}
