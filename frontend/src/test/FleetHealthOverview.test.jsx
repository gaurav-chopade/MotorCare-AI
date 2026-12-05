import React from 'react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import FleetHealthOverview from '../components/FleetHealthOverview';
import { getMotorHealthSummary } from '../services/api';

vi.mock('../services/api', () => ({ getMotorHealthSummary: vi.fn() }));

describe('FleetHealthOverview', () => {
  beforeEach(() => vi.clearAllMocks());

  it('renders health KPIs and motors from the backend response', async () => {
    getMotorHealthSummary.mockResolvedValue({
      healthy: 4,
      warning: 1,
      critical: 1,
      openAlerts: 2,
      motors: [{ motorId: 9, motorCode: 'PUMP-09', motorName: 'Cooling pump', healthScore: 42, condition: 'CRITICAL' }],
    });

    render(<FleetHealthOverview/>);

    expect(await screen.findByText('Cooling pump')).toBeInTheDocument();
    expect(screen.getByText('PUMP-09 · Health score 42')).toBeInTheDocument();
    expect(screen.getByText('4')).toBeInTheDocument();
    expect(screen.getByText('2')).toBeInTheDocument();
  });
});
