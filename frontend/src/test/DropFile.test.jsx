import React from 'react';
import {describe,it,expect,vi} from 'vitest';
import {render,screen,fireEvent} from '@testing-library/react';
import {DropFile} from '../App';

describe('DropFile',()=>{
 it('accepts a CSV selected through the file picker',()=>{
  const onFile=vi.fn();render(<DropFile accept=".csv,text/csv" onFile={onFile} label="Drop CSV"/>);
  const file=new File(['temperature_c\n55'],'motor.csv',{type:'text/csv'});
  fireEvent.change(screen.getByLabelText(/Drop CSV/i),{target:{files:[file]}});
  expect(onFile).toHaveBeenCalledWith(file);
 });
 it('rejects a file with an unsupported extension',()=>{
  const onFile=vi.fn();render(<DropFile accept=".csv" onFile={onFile} label="Drop CSV"/>);
  const invalid=new File(['x'],'image.png',{type:'image/png'});
  fireEvent.change(screen.getByLabelText(/Drop CSV/i),{target:{files:[invalid]}});
  expect(onFile).toHaveBeenCalledWith(null);
 });
 it('supports dropping multiple MATLAB files',()=>{
  const onFiles=vi.fn();render(<DropFile accept=".mat" multiple files={[]} onFiles={onFiles} label="Drop MAT"/>);
  const a=new File(['a'],'one.mat'),b=new File(['b'],'two.mat');
  fireEvent.drop(screen.getByText('Drop MAT').closest('label'),{dataTransfer:{files:[a,b]}});
  expect(onFiles).toHaveBeenCalledWith([a,b]);
 });
});
