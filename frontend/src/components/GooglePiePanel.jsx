import React from 'react';
import { Chart } from 'react-google-charts';

export default function GooglePiePanel({title,subtitle,values,emptyText}){
 const rows=values.filter(([,value])=>Number(value)>0),data=[['Category','Count'],...rows];
 const options={pieHole:0.48,legend:{position:'bottom',textStyle:{color:'#667085',fontSize:11}},chartArea:{left:12,top:12,width:'94%',height:'78%'},backgroundColor:'transparent',colors:['#299b73','#e2a13c','#d96660','#4778d5','#8268d7','#8b98aa'],pieSliceText:'percentage',tooltip:{text:'both'}};
 return <section className="panel"><div className="panel-head"><div><h3>{title}</h3><p>{subtitle}</p></div><span className="muted">Condition totals</span></div>{rows.length?<Chart chartType="PieChart" width="100%" height="255px" data={data} options={options}/>:<div className="empty">{emptyText}</div>}</section>;
}
